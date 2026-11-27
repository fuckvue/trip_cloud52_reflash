package com.kawa.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

/**
 * 一个可被 Agent / MCP 调用的工具
 */
public interface AgentTool {

    /** 所属领域：travel（旅游）/ ota（车载 OTA 运维），由 trip.ai.domain 选择 */
    default String domain() {
        return "travel";
    }

    /** 工具名，snake_case，MCP 客户端看到的就是这个名字 */
    String name();

    /** 给模型看的说明，要写清楚什么时候用、参数怎么填 */
    String description();

    /** JSON Schema，描述入参 */
    ObjectNode inputSchema();

    /** 执行 */
    ToolOutcome invoke(JsonNode args) throws Exception;
}
