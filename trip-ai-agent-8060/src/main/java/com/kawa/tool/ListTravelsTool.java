package com.kawa.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 列游记列表
 */
@Component
public class ListTravelsTool implements AgentTool {

    private final TripRepository repo;

    public ListTravelsTool(TripRepository repo) {
        this.repo = repo;
    }

    @Override
    public String name() {
        return "list_travels";
    }

    @Override
    public String description() {
        return "按目的地或关键词查询用户游记（含行程天数、人均花费）。"
                + "用户想看真实游客体验、行程安排、花销参考时使用。";
    }

    @Override
    public ObjectNode inputSchema() {
        ObjectNode schema = Schemas.schema();
        Schemas.str(schema, "destName", "目的地名称，可留空");
        Schemas.str(schema, "keyword", "标题/摘要关键词");
        Schemas.integer(schema, "limit", "返回条数，默认 5，最大 20");
        return schema;
    }

    @Override
    public ToolOutcome invoke(JsonNode args) {
        List<Map<String, Object>> rows = repo.findTravels(
                args.path("destName").asText(null), args.path("keyword").asText(null), args.path("limit").asInt(5));

        ObjectNode root = Json.MAPPER.createObjectNode();
        root.put("tool", name());
        root.put("total", rows.size());
        ArrayNode items = root.putArray("items");
        List<Citation> citations = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            long id = Json.asLong(row.get("id"), 0);
            ObjectNode item = Json.sub(row, "id", "title", "destName", "summary", "day", "person",
                    "avgConsume", "viewnum", "favornum");
            item.put("docType", "travel");
            item.put("url", "/views/travel/detail.html?id=" + id);
            items.add(item);
            citations.add(Citation.builder().docType("travel").sourceId(id)
                    .title(row.get("title") == null ? null : String.valueOf(row.get("title")))
                    .destName(row.get("destName") == null ? null : String.valueOf(row.get("destName")))
                    .url("/views/travel/detail.html?id=" + id)
                    .snippet(row.get("summary") == null ? null : String.valueOf(row.get("summary"))).build());
        }
        return ToolOutcome.of(root, citations);
    }
}
