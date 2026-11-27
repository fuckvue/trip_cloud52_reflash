package com.kawa.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.kawa.rag.Hit;
import com.kawa.rag.RagService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * RAG 检索工具：Agent 回答「怎么玩 / 有什么攻略」时的第一入口。
 */
@Component
public class SearchKnowledgeTool implements AgentTool {

    private final RagService ragService;

    public SearchKnowledgeTool(RagService ragService) {
        this.ragService = ragService;
    }

    @Override
    public String name() {
        return "search_knowledge";
    }

    @Override
    public String description() {
        return "在平台的攻略/游记知识库中做混合检索（向量余弦 + BM25）。"
                + "当用户询问目的地玩法、行程、注意事项、美食、亲子游、游记体验等开放性问题时，优先调用本工具。"
                + "返回标题、命中片段和原文地址。";
    }

    @Override
    public ObjectNode inputSchema() {
        ObjectNode schema = Schemas.schema();
        Schemas.str(schema, "query", "用户问题或检索关键词，中文优先，例如「广州长隆亲子游怎么安排」");
        Schemas.integer(schema, "topK", "返回条数，默认 5，最大 10");
        return Schemas.required(schema, "query");
    }

    @Override
    public ToolOutcome invoke(JsonNode args) {
        String query = args.path("query").asText("").trim();
        int topK = args.path("topK").asInt(5);
        if (topK <= 0) {
            topK = 5;
        }
        topK = Math.min(topK, 10);

        List<Hit> hits = ragService.search(query, topK);
        ObjectNode root = Json.MAPPER.createObjectNode();
        root.put("tool", name());
        root.put("query", query);
        root.put("total", hits.size());
        ArrayNode arr = root.putArray("hits");
        List<Citation> citations = new ArrayList<>();
        for (Hit hit : hits) {
            if (hit.getChunk() == null) {
                continue;
            }
            ObjectNode h = arr.addObject();
            h.put("docType", hit.getChunk().getDocType());
            h.put("sourceId", sourceId(hit.getChunk().getDocId()));
            h.put("title", hit.getChunk().getTitle());
            h.put("destName", hit.getChunk().getDestName());
            h.put("url", hit.getChunk().getUrl());
            h.put("snippet", hit.getSnippet());
            h.put("score", hit.getScore());
            h.put("matchedBy", hit.getMatchedBy());

            citations.add(Citation.builder()
                    .docType(hit.getChunk().getDocType())
                    .sourceId(sourceId(hit.getChunk().getDocId()))
                    .title(hit.getChunk().getTitle())
                    .destName(hit.getChunk().getDestName())
                    .url(hit.getChunk().getUrl())
                    .snippet(hit.getSnippet())
                    .build());
        }
        return ToolOutcome.of(root, citations);
    }

    private static Long sourceId(String docId) {
        if (docId == null) {
            return null;
        }
        int i = docId.indexOf(':');
        try {
            return i < 0 ? null : Long.parseLong(docId.substring(i + 1));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
