package com.kawa.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kawa.agent.AgentAnswer;
import com.kawa.agent.AgentStreamListener;
import com.kawa.agent.ConversationMemory;
import com.kawa.agent.ToolInvocation;
import com.kawa.agent.TravelAgent;
import com.kawa.config.AiProperties;
import com.kawa.llm.LlmToolSpec;
import com.kawa.mcp.McpSessions;
import com.kawa.rag.EmbeddingModel;
import com.kawa.rag.RagService;
import com.kawa.tool.AgentTool;
import com.kawa.tool.ToolRegistry;
import com.kawa.utils.R;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import javax.annotation.PreDestroy;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 对外的聊天与自检接口
 */
@Slf4j
@RestController
@RequestMapping("/ai")
public class ChatController {

    /** SSE 超时时间：一次问答最长 3 分钟 */
    private static final long SSE_TIMEOUT = 180_000L;

    private final TravelAgent agent;
    private final ConversationMemory memory;
    private final ToolRegistry toolRegistry;
    private final RagService ragService;
    private final EmbeddingModel embeddingModel;
    private final AiProperties props;
    private final McpSessions mcpSessions;
    private final ObjectMapper mapper;

    /** 流式请求专用线程池，避免长时间占用 Tomcat 工作线程 */
    private final ExecutorService streamExecutor;

    public ChatController(TravelAgent agent, ConversationMemory memory, ToolRegistry toolRegistry,
                          RagService ragService, EmbeddingModel embeddingModel, AiProperties props,
                          McpSessions mcpSessions, ObjectMapper mapper) {
        this.agent = agent;
        this.memory = memory;
        this.toolRegistry = toolRegistry;
        this.ragService = ragService;
        this.embeddingModel = embeddingModel;
        this.props = props;
        this.mcpSessions = mcpSessions;
        this.mapper = mapper;
        AtomicInteger seq = new AtomicInteger();
        this.streamExecutor = Executors.newFixedThreadPool(8, r -> {
            Thread t = new Thread(r, "ai-stream-" + seq.incrementAndGet());
            t.setDaemon(true);
            return t;
        });
    }

    @PreDestroy
    public void shutdown() {
        streamExecutor.shutdownNow();
    }

    /**
     * 和智能体对话（一次性返回）
     *
     * <pre>
     * curl -X POST http://127.0.0.1:8060/ai/chat \
     *      -H "Content-Type: application/json" \
     *      -d '{"sessionId":"u1","message":"广州长隆亲子游怎么安排"}'
     * </pre>
     */
    @PostMapping("/chat")
    public R<AgentAnswer> chat(@RequestBody(required = false) ChatRequest request) {
        if (request == null || request.getMessage() == null || request.getMessage().trim().isEmpty()) {
            return R.error(R.CODE_ERROR_PARAM, "message 不能为空");
        }
        return R.ok(agent.chat(request.getSessionId(), request.getMessage(), Boolean.TRUE.equals(request.getWebSearch())));
    }

    /**
     * 和智能体对话（流式，SSE）
     *
     * <p>事件类型：
     * <ul>
     *     <li>meta  —— 本次用的模型</li>
     *     <li>delta —— 增量文本</li>
     *     <li>reset —— 丢弃已收到的文本（这一轮其实是工具调用）</li>
     *     <li>tool  —— 一次工具调用结束</li>
     *     <li>done  —— 结束，带完整答案、引用和工具轨迹</li>
     *     <li>error —— 出错</li>
     * </ul>
     */
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatStream(@RequestBody(required = false) ChatRequest request) {
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT);
        if (request == null || request.getMessage() == null || request.getMessage().trim().isEmpty()) {
            try {
                emitter.send(SseEmitter.event().name("error").data("{\"message\":\"message 不能为空\"}"));
            } catch (Exception ignored) {
                // 客户端可能已经断开
            }
            emitter.complete();
            return emitter;
        }

        emitter.onTimeout(emitter::complete);
        emitter.onError(e -> log.debug("SSE 连接异常: {}", e.getMessage()));

        String question = request.getMessage();
        String sessionId = request.getSessionId();
        boolean webSearch = Boolean.TRUE.equals(request.getWebSearch());
        streamExecutor.submit(() -> {
            try {
                agent.chatStream(sessionId, question, webSearch, new AgentStreamListener() {
                    @Override
                    public void onMeta(String sid, String model, boolean fallback) {
                        Map<String, Object> meta = new LinkedHashMap<>();
                        meta.put("sessionId", sid);
                        meta.put("model", model);
                        meta.put("fallback", fallback);
                        send(emitter, "meta", meta);
                    }

                    @Override
                    public void onDelta(String text) {
                        if (text == null || text.isEmpty()) {
                            return;
                        }
                        Map<String, Object> data = new LinkedHashMap<>();
                        data.put("text", text);
                        send(emitter, "delta", data);
                    }

                    @Override
                    public void onReset() {
                        send(emitter, "reset", new LinkedHashMap<>());
                    }

                    @Override
                    public void onTool(ToolInvocation invocation) {
                        send(emitter, "tool", invocation);
                    }

                    @Override
                    public void onDone(AgentAnswer answer) {
                        send(emitter, "done", answer);
                        emitter.complete();
                    }

                    @Override
                    public void onError(String message) {
                        Map<String, Object> err = new LinkedHashMap<>();
                        err.put("message", message);
                        send(emitter, "error", err);
                        emitter.complete();
                    }
                });
            } catch (Exception e) {
                log.warn("流式问答异常: {}", e.getMessage());
                Map<String, Object> err = new LinkedHashMap<>();
                err.put("message", e.getMessage());
                send(emitter, "error", err);
                emitter.complete();
            }
        });
        return emitter;
    }

    private void send(SseEmitter emitter, String event, Object payload) {
        try {
            String json = payload instanceof String ? (String) payload : mapper.writeValueAsString(payload);
            emitter.send(SseEmitter.event().name(event).data(json));
        } catch (Exception e) {
            // 客户端断开很常见，忽略即可
            log.debug("SSE 发送失败({}): {}", event, e.getMessage());
        }
    }

    /** 清空某个会话的记忆 */
    @PostMapping("/session/clear")
    public R<Boolean> clearSession(@RequestParam String sessionId) {
        memory.clear(sessionId);
        return R.ok(true);
    }

    /** 服务自检 */
    @GetMapping("/health")
    public R<Map<String, Object>> health() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("status", "UP");
        map.put("app", "trip-ai-agent-8060");
        map.put("domain", props.getDomain());
        map.put("llmEnabled", props.getLlm().isEnabled());
        map.put("llmConfigured", props.getLlm().getApiKey() != null && !props.getLlm().getApiKey().isEmpty());
        map.put("llmModel", props.getLlm().getModel());
        map.put("embeddingModel", embeddingModel.name());
        map.put("embeddingDim", embeddingModel.dim());
        map.put("tools", toolRegistry.all().size());
        map.put("chatSessions", memory.sessionCount());
        map.put("mcpSessions", mcpSessions.size());
        map.put("streaming", true);
        Map<String, Object> rag = new LinkedHashMap<>();
        rag.put("chunksInMemory", ragService.stats().get("chunkInMemory"));
        rag.put("topK", props.getRag().getTopK());
        map.put("rag", rag);
        return R.ok(map);
    }

    /** 列出 Agent / MCP 共用的工具清单，方便调试 */
    @GetMapping("/tools")
    public R<List<Map<String, Object>>> tools() {
        List<Map<String, Object>> list = new ArrayList<>();
        for (AgentTool tool : toolRegistry.all()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("name", tool.name());
            m.put("description", tool.description());
            m.put("inputSchema", tool.inputSchema());
            list.add(m);
        }
        return R.ok(list);
    }

    /** 给前端调试用：模型看到的工具签名 */
    @GetMapping("/tool-specs")
    public R<List<LlmToolSpec>> toolSpecs() {
        return R.ok(toolRegistry.specs());
    }

    /** 测试用：等待线程池结束（不在生产路径上） */
    void awaitStreams() throws InterruptedException {
        streamExecutor.awaitTermination(1, TimeUnit.SECONDS);
    }
}
