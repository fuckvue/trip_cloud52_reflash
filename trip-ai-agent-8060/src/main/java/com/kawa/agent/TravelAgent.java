package com.kawa.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kawa.config.AiProperties;
import com.kawa.llm.ChatModel;
import com.kawa.llm.LlmCompletion;
import com.kawa.llm.LlmMessage;
import com.kawa.llm.LlmToolCall;
import com.kawa.llm.OpenAiChatModel;
import com.kawa.llm.RuleBasedChatModel;
import com.kawa.llm.StreamCallback;
import com.kawa.tool.Citation;
import com.kawa.tool.ToolOutcome;
import com.kawa.tool.ToolRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Agent 编排核心：ReAct 式的「模型 -> 工具 -> 模型」循环。
 *
 * <pre>
 *   用户问题
 *      │
 *      ▼
 *   拼系统提示词 + 会话历史 ──▶ 模型(带 tools，流式)
 *      │                              │
 *      │              有 tool_calls ──┴──▶ 执行工具(检索/查库) ──▶ 结果回填 ──┐
 *      │                                                                    │
 *      └──────────────── 没有 tool_calls，边生成边推给前端 ◀─────────────────┘
 * </pre>
 *
 * 大模型不可用时自动切到 {@link RuleBasedChatModel}，工具链和 RAG 检索逻辑完全一致。
 */
@Slf4j
@Service
public class TravelAgent {

    private final ToolRegistry registry;
    private final OpenAiChatModel primaryModel;
    private final RuleBasedChatModel fallbackModel;
    private final AiProperties props;
    private final ObjectMapper mapper;
    private final ConversationMemory memory;
    private final ChatLogRepository chatLog;

    public TravelAgent(ToolRegistry registry,
                       OpenAiChatModel primaryModel,
                       RuleBasedChatModel fallbackModel,
                       AiProperties props,
                       ObjectMapper mapper,
                       ConversationMemory memory,
                       ChatLogRepository chatLog) {
        this.registry = registry;
        this.primaryModel = primaryModel;
        this.fallbackModel = fallbackModel;
        this.props = props;
        this.mapper = mapper;
        this.memory = memory;
        this.chatLog = chatLog;
    }

    /** 一次性返回（给 curl / MCP 用） */
    public AgentAnswer chat(String sessionId, String question) {
        return chat(sessionId, question, false);
    }

    /** 带联网搜索开关的一次性问答 */
    public AgentAnswer chat(String sessionId, String question, boolean webSearch) {
        AtomicReference<AgentAnswer> ref = new AtomicReference<>();
        chatStream(sessionId, question, webSearch, new AgentStreamListener() {
            @Override
            public void onDone(AgentAnswer answer) {
                ref.set(answer);
            }
        });
        AgentAnswer answer = ref.get();
        return answer != null ? answer : AgentAnswer.builder()
                .sessionId(sessionId).answer("抱歉，服务没有返回结果。").model("none")
                .fallback(true).costMs(0).toolCalls(new ArrayList<>()).citations(new ArrayList<>()).build();
    }

    /** 不带会话记忆的一次问答（给 MCP / 单次调用用） */
    public AgentAnswer ask(String question) {
        return chat("mcp-" + UUID.randomUUID(), question);
    }

    /**
     * 流式问答：模型边生成边通过 listener 回调，工具调用过程也会回调。
     */
    public void chatStream(String sessionId, String question, AgentStreamListener listener) {
        chatStream(sessionId, question, false, listener);
    }

    /** 流式问答（带联网搜索开关）：webSearch=true 时引导模型先联网再回答 */
    public void chatStream(String sessionId, String question, boolean webSearch, AgentStreamListener listener) {
        long begin = System.currentTimeMillis();
        String sid = (sessionId == null || sessionId.trim().isEmpty()) ? UUID.randomUUID().toString() : sessionId.trim();
        String q = question == null ? "" : question.trim();

        if (q.isEmpty()) {
            AgentAnswer empty = AgentAnswer.builder().sessionId(sid).answer("请输入你想问的旅行问题～")
                    .model("none").fallback(true).costMs(0).toolCalls(new ArrayList<>())
                    .citations(new ArrayList<>()).build();
            listener.onDone(empty);
            return;
        }

        List<LlmMessage> messages = new ArrayList<>();
        String systemPrompt = props.getLlm().getSystemPrompt();
        if (webSearch) {
            systemPrompt += "\n\n【本轮已开启联网搜索】"
                    + "1) 先检索知识库；知识库没有覆盖、或问题涉及最新版本/时效性信息时，调用 web_search；"
                    + "2) 搜索摘要通常足够，只有摘要明显不足时才调用 fetch_web_page，最多抓 1 个页面；"
                    + "3) 工具调用不要超过 4 次，拿到足够信息就立刻给结论，末尾列出引用的 URL。";
        }
        messages.add(LlmMessage.system(systemPrompt));
        messages.addAll(memory.get(sid));
        messages.add(LlmMessage.user(q));

        List<ToolInvocation> trace = new ArrayList<>();
        List<Citation> citations = new ArrayList<>();
        String answer = null;
        ChatModel active = primaryModel.available() ? primaryModel : fallbackModel;
        boolean primaryFailed = !primaryModel.available();
        listener.onMeta(sid, active.name(), primaryFailed);

        int maxRounds = Math.max(1, props.getLlm().getMaxToolRounds());
        // 单次问答的工具调用总预算：模型容易「搜一次再抓五个页面」停不下来，用完就强制它总结
        int maxTotalCalls = Math.max(3, props.getLlm().getMaxToolsPerRound() * 2);
        int totalToolCalls = 0;
        for (int round = 0; round < maxRounds && answer == null; round++) {
            LlmCompletion completion;
            StringBuilder roundText = new StringBuilder();
            StreamCallback callback = text -> {
                roundText.append(text);
                listener.onDelta(text);
            };
            try {
                completion = active.stream(messages, registry.specs(), callback);
            } catch (Exception e) {
                log.warn("大模型调用失败，改用规则引擎兜底: {}", e.getMessage());
                if (roundText.length() > 0) {
                    listener.onReset();
                }
                active = fallbackModel;
                primaryFailed = true;
                listener.onMeta(sid, active.name(), true);
                completion = fallbackModel.stream(messages, registry.specs(), callback);
            }

            if (!completion.hasToolCalls()) {
                answer = completion.getContent();
                break;
            }

            // 这一轮其实是工具调用，前面若已经推了文本就作废
            if (roundText.length() > 0) {
                listener.onReset();
            }

            messages.add(LlmMessage.builder()
                    .role("assistant")
                    .content(completion.getContent())
                    .toolCalls(completion.getToolCalls())
                    .build());

            int budget = Math.max(1, props.getLlm().getMaxToolsPerRound());
            int used = 0;
            for (LlmToolCall call : completion.getToolCalls()) {
                // 总预算用完，或单轮调用过头：都直接拒绝执行，逼模型回到总结
                boolean overTotal = totalToolCalls >= maxTotalCalls;
                boolean overRound = used >= budget;
                used++;
                if (overTotal || overRound) {
                    messages.add(LlmMessage.tool(call.getId(), call.getName(), overTotal
                            ? "（工具调用总次数已用完，未执行。请基于已有信息直接回答。）"
                            : "（本轮工具调用已达上限，未执行。请基于已有结果直接回答。）"));
                    continue;
                }
                long t0 = System.currentTimeMillis();
                totalToolCalls++;
                ToolOutcome outcome = registry.invoke(call.getName(), call.parseArguments(mapper));
                long cost = System.currentTimeMillis() - t0;
                String text = outcome.getText();
                ToolInvocation invocation = new ToolInvocation(call.getName(), call.getArguments(),
                        truncate(text, 1200), outcome.isError(), cost);
                trace.add(invocation);
                citations.addAll(outcome.getCitations());
                listener.onTool(invocation);
                messages.add(LlmMessage.tool(call.getId(), call.getName(),
                        truncate(text, props.getAgent().getMaxToolResultChars())));
            }
            if (totalToolCalls >= maxTotalCalls) {
                messages.add(LlmMessage.system("【系统】本轮工具调用次数已用完，请立即基于上面已经拿到的信息给出最终回答，"
                        + "不要再调用任何工具；信息不足就说明不足。"));
            }
        }

        // 轮次用尽还没给答案：让规则引擎基于已拿到的工具结果做最后一次总结
        if (answer == null || answer.trim().isEmpty()) {
            try {
                if (answer == null) {
                    listener.onReset();
                }
                // 先让大模型「不带工具」总结一次，避免直接把工具原文当答案
                if (active == primaryModel && primaryModel.available()) {
                    try {
                        LlmCompletion forced = primaryModel.complete(messages, java.util.Collections.emptyList());
                        if (forced != null && forced.getContent() != null && !forced.getContent().trim().isEmpty()) {
                            answer = forced.getContent();
                            listener.onDelta(answer);
                        }
                    } catch (Exception ignored) {
                        // 下面用规则引擎兜底
                    }
                }
                if (answer == null || answer.trim().isEmpty()) {
                    answer = fallbackModel.complete(messages, registry.specs()).getContent();
                }
                if (answer != null && !answer.isEmpty()) {
                    listener.onDelta(answer);
                }
            } catch (Exception e) {
                log.warn("兜底总结失败: {}", e.getMessage());
            }
        }
        if (answer == null || answer.trim().isEmpty()) {
            answer = "抱歉，这次没能得出结论。可以换个说法再问一次，或者直接看「攻略榜单」。";
            listener.onDelta(answer);
        }

        long cost = System.currentTimeMillis() - begin;
        boolean fallback = primaryFailed;
        String modelName = fallback ? fallbackModel.name() : primaryModel.name();

        memory.append(sid, q, answer);
        chatLog.save(sid, q, answer, trace, citations, modelName, cost);

        AgentAnswer result = AgentAnswer.builder()
                .sessionId(sid)
                .answer(answer)
                .model(modelName)
                .fallback(fallback)
                .costMs(cost)
                .toolCalls(trace)
                .citations(dedupe(citations))
                .build();
        listener.onDone(result);
    }

    private static List<Citation> dedupe(List<Citation> raw) {
        Map<String, Citation> map = new LinkedHashMap<>();
        for (Citation c : raw) {
            if (c == null) {
                continue;
            }
            String key = c.getDocType() + "#" + c.getSourceId() + "#" + c.getTitle();
            map.putIfAbsent(key, c);
        }
        return new ArrayList<>(map.values());
    }

    private static String truncate(String text, int max) {
        if (text == null) {
            return "";
        }
        return text.length() <= max ? text : text.substring(0, max) + "…(已截断)";
    }
}
