package com.kawa.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.kawa.config.AiProperties;
import com.kawa.llm.LlmToolSpec;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 工具注册表：Spring 会把所有 {@link AgentTool} 实现自动注入进来，
 * 再按当前领域（{@code trip.ai.domain}）过滤，Agent 和 MCP 共用同一份清单。
 *
 * <p>同一个服务既能当「旅游助手」也能当「OTA 运维助手」，换领域只改配置，不动代码。
 */
@Slf4j
@Component
public class ToolRegistry {

    private final Map<String, AgentTool> tools;

    public ToolRegistry(List<AgentTool> beans, AiProperties props) {
        String domain = props.getDomain() == null ? "travel" : props.getDomain().trim();
        Map<String, AgentTool> map = new LinkedHashMap<>();
        beans.stream()
                .filter(t -> "*".equals(t.domain()) || t.domain().equalsIgnoreCase(domain))
                .sorted(Comparator.comparing(AgentTool::name))
                .forEach(t -> map.put(t.name(), t));
        this.tools = Collections.unmodifiableMap(map);
        log.info("领域[{}] 注册 {} 个 Agent 工具: {}", domain, tools.size(), tools.keySet());
    }

    public Collection<AgentTool> all() {
        return tools.values();
    }

    public Optional<AgentTool> find(String name) {
        return Optional.ofNullable(name == null ? null : tools.get(name));
    }

    public List<LlmToolSpec> specs() {
        List<LlmToolSpec> specs = new ArrayList<>(tools.size());
        for (AgentTool t : tools.values()) {
            specs.add(new LlmToolSpec(t.name(), t.description(), t.inputSchema()));
        }
        return specs;
    }

    /** 执行工具；异常一律转成 error 结果，不让 Agent 循环崩掉 */
    public ToolOutcome invoke(String name, JsonNode args) {
        Optional<AgentTool> tool = find(name);
        if (!tool.isPresent()) {
            return ToolOutcome.error("未知工具: " + name);
        }
        long begin = System.currentTimeMillis();
        try {
            ToolOutcome outcome = tool.get().invoke(args == null ? Json.MAPPER.createObjectNode() : args);
            log.debug("工具 {} 执行完成, 耗时 {} ms", name, System.currentTimeMillis() - begin);
            return outcome == null ? ToolOutcome.error("工具无返回: " + name) : outcome;
        } catch (Exception e) {
            log.warn("工具 {} 执行失败: {}", name, e.getMessage());
            return ToolOutcome.error("工具执行失败: " + e.getMessage());
        }
    }

    public String describeAll() {
        StringBuilder sb = new StringBuilder();
        for (AgentTool t : tools.values()) {
            sb.append("- ").append(t.name()).append(": ").append(t.description()).append('\n');
        }
        return sb.toString();
    }
}
