package com.kawa.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 目的地查询
 */
@Component
public class ListDestinationsTool implements AgentTool {

    private final TripRepository repo;

    public ListDestinationsTool(TripRepository repo) {
        this.repo = repo;
    }

    @Override
    public String name() {
        return "list_destinations";
    }

    @Override
    public String description() {
        return "查询平台支持的目的地（国家/省份/城市），支持中文名或英文名模糊匹配。"
                + "用户问「有哪些目的地」「有没有 XX 这个地方」时使用。";
    }

    @Override
    public ObjectNode inputSchema() {
        ObjectNode schema = Schemas.schema();
        Schemas.str(schema, "keyword", "目的地中文名或英文名，可留空表示按 id 取前 N 个");
        Schemas.integer(schema, "limit", "返回条数，默认 10，最大 50");
        return schema;
    }

    @Override
    public ToolOutcome invoke(JsonNode args) {
        List<Map<String, Object>> rows = repo.findDestinations(
                args.path("keyword").asText(null), args.path("limit").asInt(10));
        ObjectNode root = Json.MAPPER.createObjectNode();
        root.put("tool", name());
        root.put("total", rows.size());
        ArrayNode items = root.putArray("items");
        for (Map<String, Object> row : rows) {
            items.add(Json.sub(row, "id", "name", "english", "parentName", "info"));
        }
        return ToolOutcome.of(root);
    }
}
