package com.kawa.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Map;

/**
 * 查一篇游记的完整内容
 */
@Component
public class GetTravelTool implements AgentTool {

    private final TripRepository repo;

    public GetTravelTool(TripRepository repo) {
        this.repo = repo;
    }

    @Override
    public String name() {
        return "get_travel";
    }

    @Override
    public String description() {
        return "根据游记 id 查询完整游记（含正文节选、天数、人均花费）。";
    }

    @Override
    public ObjectNode inputSchema() {
        ObjectNode schema = Schemas.schema();
        Schemas.integer(schema, "id", "游记 id，例如 1");
        return Schemas.required(schema, "id");
    }

    @Override
    public ToolOutcome invoke(JsonNode args) {
        long id = args.path("id").asLong(0);
        ObjectNode root = Json.MAPPER.createObjectNode();
        root.put("tool", name());
        if (id <= 0) {
            root.put("error", "缺少有效的 id");
            return ToolOutcome.of(root, Collections.emptyList());
        }
        Map<String, Object> row = repo.getTravel(id);
        if (row == null || row.isEmpty()) {
            root.put("error", "没有找到 id=" + id + " 的游记");
            return ToolOutcome.of(root, Collections.emptyList());
        }
        ObjectNode item = Json.sub(row, "id", "title", "destName", "summary", "content", "day", "person",
                "avgConsume", "viewnum", "favornum", "thumbsupnum", "travelTime");
        item.put("docType", "travel");
        item.put("url", "/views/travel/detail.html?id=" + id);
        root.set("item", item);
        return ToolOutcome.of(root, Collections.singletonList(Citation.builder()
                .docType("travel").sourceId(id).title(String.valueOf(row.get("title")))
                .destName(String.valueOf(row.get("destName")))
                .url("/views/travel/detail.html?id=" + id)
                .snippet(String.valueOf(row.get("summary"))).build()));
    }
}
