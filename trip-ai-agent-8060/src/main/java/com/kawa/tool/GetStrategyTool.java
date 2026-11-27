package com.kawa.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Map;

/**
 * 查一篇攻略的完整内容（含正文）
 */
@Component
public class GetStrategyTool implements AgentTool {

    private final TripRepository repo;

    public GetStrategyTool(TripRepository repo) {
        this.repo = repo;
    }

    @Override
    public String name() {
        return "get_strategy";
    }

    @Override
    public String description() {
        return "根据攻略 id 查询完整攻略（标题、目的地、摘要、正文节选）。"
                + "当用户指定了某篇攻略的编号，或需要引用正文细节时使用。";
    }

    @Override
    public ObjectNode inputSchema() {
        ObjectNode schema = Schemas.schema();
        Schemas.integer(schema, "id", "攻略 id，例如 1");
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
        Map<String, Object> row = repo.getStrategy(id);
        if (row == null || row.isEmpty()) {
            root.put("error", "没有找到 id=" + id + " 的攻略");
            return ToolOutcome.of(root, Collections.emptyList());
        }
        ObjectNode item = Json.sub(row, "id", "title", "subTitle", "destName", "themeName", "catalogName",
                "summary", "content", "viewnum", "favornum", "thumbsupnum", "replynum", "createTime");
        item.put("docType", "strategy");
        item.put("url", "/views/strategy/detail.html?id=" + id);
        root.set("item", item);
        return ToolOutcome.of(root, Collections.singletonList(Citation.builder()
                .docType("strategy").sourceId(id).title(String.valueOf(row.get("title")))
                .destName(String.valueOf(row.get("destName")))
                .url("/views/strategy/detail.html?id=" + id)
                .snippet(String.valueOf(row.get("summary"))).build()));
    }
}
