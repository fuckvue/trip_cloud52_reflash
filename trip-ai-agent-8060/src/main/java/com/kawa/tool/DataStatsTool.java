package com.kawa.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 数据统计：回答「一共多少篇攻略 / 知识库多大」
 */
@Component
public class DataStatsTool implements AgentTool {

    private final TripRepository repo;

    public DataStatsTool(TripRepository repo) {
        this.repo = repo;
    }

    @Override
    public String name() {
        return "data_stats";
    }

    @Override
    public String description() {
        return "统计平台数据规模：攻略数、游记数、目的地数、知识库切块数。"
                + "用户问「一共多少」「数据量」「知识库有多大」时使用。";
    }

    @Override
    public ObjectNode inputSchema() {
        return Schemas.schema();
    }

    @Override
    public ToolOutcome invoke(JsonNode args) {
        long chunkCount = repo.count("ai_rag_chunk");
        Map<String, Object> stats = repo.counts(chunkCount);
        ObjectNode root = Json.MAPPER.createObjectNode();
        root.put("tool", name());
        root.set("stats", Json.MAPPER.valueToTree(stats));
        return ToolOutcome.of(root);
    }
}
