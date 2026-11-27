package com.kawa.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 按目的地/关键词列出攻略列表（结构化，适合「列出广州的攻略」这类问题）
 */
@Component
public class ListStrategiesTool implements AgentTool {

    private final TripRepository repo;

    public ListStrategiesTool(TripRepository repo) {
        this.repo = repo;
    }

    @Override
    public String name() {
        return "list_strategies";
    }

    @Override
    public String description() {
        return "按目的地或关键词查询攻略列表，返回 id、标题、摘要、浏览量、点赞量。"
                + "用户要「列一下」「有哪些攻略」「按热度看看」时使用；已知目的地名时传 destName 更准。";
    }

    @Override
    public ObjectNode inputSchema() {
        ObjectNode schema = Schemas.schema();
        Schemas.str(schema, "destName", "目的地名称，例如 广州、成都、东京；可留空");
        Schemas.str(schema, "keyword", "标题/摘要里的关键词，例如 亲子、美食、三天两夜");
        Schemas.integer(schema, "limit", "返回条数，默认 5，最大 20");
        return schema;
    }

    @Override
    public ToolOutcome invoke(JsonNode args) {
        String destName = args.path("destName").asText(null);
        String keyword = args.path("keyword").asText(null);
        int limit = args.path("limit").asInt(5);
        List<Map<String, Object>> rows = repo.findStrategies(destName, keyword, limit);

        ObjectNode root = Json.MAPPER.createObjectNode();
        root.put("tool", name());
        root.put("total", rows.size());
        ArrayNode items = root.putArray("items");
        List<Citation> citations = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            long id = Json.asLong(row.get("id"), 0);
            ObjectNode item = Json.sub(row, "id", "title", "subTitle", "destName", "themeName", "catalogName",
                    "summary", "viewnum", "favornum", "thumbsupnum");
            item.put("docType", "strategy");
            item.put("url", "/views/strategy/detail.html?id=" + id);
            items.add(item);
            citations.add(Citation.builder().docType("strategy").sourceId(id)
                    .title(str(row.get("title"))).destName(str(row.get("destName")))
                    .url("/views/strategy/detail.html?id=" + id).snippet(str(row.get("summary"))).build());
        }
        return ToolOutcome.of(root, citations);
    }

    private static String str(Object v) {
        return v == null ? null : String.valueOf(v);
    }
}
