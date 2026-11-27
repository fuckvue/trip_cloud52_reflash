package com.kawa.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 攻略榜单（按浏览/收藏/点赞/评论排序）
 */
@Component
public class StrategyRankingsTool implements AgentTool {

    private final TripRepository repo;

    public StrategyRankingsTool(TripRepository repo) {
        this.repo = repo;
    }

    @Override
    public String name() {
        return "strategy_rankings";
    }

    @Override
    public String description() {
        return "查询攻略热度榜单。metric 可选 viewnum(浏览，默认)、favornum(收藏)、thumbsupnum(点赞)、replynum(评论)。"
                + "用户问「最热门攻略」「排行榜」时使用。";
    }

    @Override
    public ObjectNode inputSchema() {
        ObjectNode schema = Schemas.schema();
        Schemas.str(schema, "metric", "排序指标：viewnum | favornum | thumbsupnum | replynum");
        Schemas.integer(schema, "limit", "返回条数，默认 5，最大 20");
        return schema;
    }

    @Override
    public ToolOutcome invoke(JsonNode args) {
        String metric = args.path("metric").asText("viewnum");
        int limit = args.path("limit").asInt(5);
        List<Map<String, Object>> rows = repo.rankings(metric, limit);

        ObjectNode root = Json.MAPPER.createObjectNode();
        root.put("tool", name());
        root.put("metric", metric);
        root.put("total", rows.size());
        ArrayNode items = root.putArray("items");
        List<Citation> citations = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            long id = Json.asLong(row.get("id"), 0);
            ObjectNode item = Json.sub(row, "id", "title", "destName", "metricValue", "viewnum", "favornum",
                    "thumbsupnum", "replynum");
            item.put("docType", "strategy");
            item.put("url", "/views/strategy/detail.html?id=" + id);
            items.add(item);
            citations.add(Citation.builder().docType("strategy").sourceId(id)
                    .title(row.get("title") == null ? null : String.valueOf(row.get("title")))
                    .destName(row.get("destName") == null ? null : String.valueOf(row.get("destName")))
                    .url("/views/strategy/detail.html?id=" + id).build());
        }
        return ToolOutcome.of(root, citations);
    }
}
