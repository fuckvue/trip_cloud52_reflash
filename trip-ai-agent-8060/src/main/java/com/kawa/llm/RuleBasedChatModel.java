package com.kawa.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 规则引擎兜底模型。
 *
 * <p>没有配置大模型 key、或者远程模型调用失败时接管：
 * 先用关键词判断意图 -> 发起工具调用 -> 拿到工具结果后用模板拼出答案。
 * 这样「Agent + 工具 + RAG」的链路在完全离线的情况下依然能演示和测试。
 */
@Slf4j
public class RuleBasedChatModel implements ChatModel {

    private static final Pattern ID_PATTERN = Pattern.compile("(?:#|编号|id\\s*[=:：]?\\s*)(\\d{1,6})",
            Pattern.CASE_INSENSITIVE);

    private final ObjectMapper mapper;

    public RuleBasedChatModel(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public String name() {
        return "rule-based-fallback";
    }

    @Override
    public boolean available() {
        return true;
    }

    @Override
    public LlmCompletion complete(List<LlmMessage> messages, List<LlmToolSpec> tools) {
        String question = lastUserQuestion(messages);
        List<LlmMessage> toolMessages = toolMessagesAfterLastUser(messages);
        if (!toolMessages.isEmpty()) {
            return LlmCompletion.ofText(compose(question, toolMessages));
        }
        return LlmCompletion.ofTools(plan(question));
    }

    // ------------------------------------------------------------------ 规划

    private List<LlmToolCall> plan(String question) {
        List<LlmToolCall> calls = new ArrayList<>();
        String q = question == null ? "" : question.trim();
        if (q.isEmpty()) {
            q = "旅行攻略";
        }

        boolean ranking = containsAny(q, "排行", "榜单", "热门", "最火", "热度", "top", "TOP", "Top");
        boolean stats = containsAny(q, "统计", "多少篇", "多少条", "数据量", "规模", "一共", "总共");
        Matcher m = ID_PATTERN.matcher(q);
        boolean detail = m.find() && containsAny(q, "攻略", "详情", "游记");

        if (ranking) {
            calls.add(call("strategy_rankings", "{\"metric\":\"viewnum\",\"limit\":5}"));
        }
        if (stats) {
            calls.add(call("data_stats", "{}"));
        }
        if (detail) {
            calls.add(call("get_strategy", "{\"id\":" + Long.parseLong(m.group(1)) + "}"));
        }
        if (calls.isEmpty()) {
            calls.add(call("search_knowledge", "{\"query\":" + quote(q) + ",\"topK\":5}"));
        }
        return calls;
    }

    private LlmToolCall call(String name, String argsJson) {
        return LlmToolCall.builder().id("rule_" + name + "_" + System.nanoTime()).name(name).arguments(argsJson).build();
    }

    // ------------------------------------------------------------------ 拼答案

    private String compose(String question, List<LlmMessage> toolMessages) {
        StringBuilder sb = new StringBuilder();
        for (LlmMessage m : toolMessages) {
            JsonNode node = parse(m.getContent());
            if (node == null) {
                continue;
            }
            String tool = node.path("tool").asText("");
            switch (tool) {
                case "search_knowledge":
                    appendSearch(sb, question, node);
                    break;
                case "list_strategies":
                    appendList(sb, node, "攻略");
                    break;
                case "list_travels":
                    appendList(sb, node, "游记");
                    break;
                case "get_strategy":
                case "get_travel":
                    appendDetail(sb, node);
                    break;
                case "strategy_rankings":
                    appendRanking(sb, node);
                    break;
                case "list_destinations":
                    appendDestinations(sb, node);
                    break;
                case "data_stats":
                    appendStats(sb, node);
                    break;
                default:
                    if (node.hasNonNull("text")) {
                        sb.append(node.get("text").asText()).append("\n\n");
                    }
            }
        }
        if (sb.length() == 0) {
            return "知识库里没有检索到和「" + (question == null ? "" : question) + "」相关的内容。\n"
                    + "可以换个说法，例如带上城市名（广州 / 成都 / 东京），或者问「攻略排行」「一共有多少篇攻略」。";
        }
        return sb.toString().trim();
    }

    private void appendSearch(StringBuilder sb, String question, JsonNode node) {
        JsonNode hits = node.path("hits");
        if (!hits.isArray() || hits.size() == 0) {
            return;
        }
        sb.append("知识库中与「").append(question == null ? "" : question).append("」相关的内容：\n");
        int i = 1;
        for (JsonNode h : hits) {
            String type = "travel".equals(h.path("docType").asText()) ? "游记" : "攻略";
            sb.append(i++).append(". 《").append(h.path("title").asText("未命名")).append("》（").append(type);
            String dest = h.path("destName").asText("");
            if (!dest.isEmpty()) {
                sb.append(" · ").append(dest);
            }
            sb.append("）\n   ").append(h.path("snippet").asText("")).append('\n');
        }
        sb.append('\n');
    }

    private void appendList(StringBuilder sb, JsonNode node, String label) {
        JsonNode items = node.path("items");
        if (!items.isArray() || items.size() == 0) {
            sb.append("没有找到匹配的").append(label).append("。\n\n");
            return;
        }
        sb.append("为你找到 ").append(node.path("total").asInt(items.size())).append(" 篇").append(label).append("：\n");
        int i = 1;
        for (JsonNode it : items) {
            sb.append(i++).append(". 《").append(it.path("title").asText("未命名")).append("》");
            String dest = it.path("destName").asText("");
            if (!dest.isEmpty()) {
                sb.append(" ｜ 目的地：").append(dest);
            }
            if (it.hasNonNull("viewnum")) {
                sb.append(" ｜ 浏览：").append(it.get("viewnum").asInt());
            }
            sb.append('\n');
            String summary = it.path("summary").asText("");
            if (!summary.isEmpty()) {
                sb.append("   ").append(summary).append('\n');
            }
        }
        sb.append('\n');
    }

    private void appendDetail(StringBuilder sb, JsonNode node) {
        JsonNode item = node.path("item");
        if (item.isMissingNode() || item.isNull() || !item.hasNonNull("title")) {
            sb.append("没有找到对应的内容。\n\n");
            return;
        }
        sb.append("《").append(item.path("title").asText()).append("》\n");
        String dest = item.path("destName").asText("");
        if (!dest.isEmpty()) {
            sb.append("目的地：").append(dest).append(" ｜ ");
        }
        sb.append("浏览：").append(item.path("viewnum").asInt());
        sb.append(" ｜ 收藏：").append(item.path("favornum").asInt()).append('\n');
        String summary = item.path("summary").asText("");
        if (!summary.isEmpty()) {
            sb.append("摘要：").append(summary).append('\n');
        }
        String content = item.path("content").asText("");
        if (!content.isEmpty()) {
            sb.append("正文节选：").append(content.length() > 600 ? content.substring(0, 600) + "…" : content).append('\n');
        }
        String url = item.path("url").asText("");
        if (!url.isEmpty()) {
            sb.append("原文：").append(url).append('\n');
        }
        sb.append('\n');
    }

    private void appendRanking(StringBuilder sb, JsonNode node) {
        JsonNode items = node.path("items");
        if (!items.isArray() || items.size() == 0) {
            return;
        }
        sb.append("攻略热度榜（按浏览）：\n");
        int i = 1;
        for (JsonNode it : items) {
            sb.append(i++).append(". 《").append(it.path("title").asText("未命名")).append("》 ｜ 浏览：")
                    .append(it.path("viewnum").asInt()).append(" ｜ 点赞：").append(it.path("thumbsupnum").asInt())
                    .append('\n');
        }
        sb.append('\n');
    }

    private void appendDestinations(StringBuilder sb, JsonNode node) {
        JsonNode items = node.path("items");
        if (!items.isArray() || items.size() == 0) {
            return;
        }
        sb.append("匹配到的目的地：");
        List<String> names = new ArrayList<>();
        for (JsonNode it : items) {
            names.add(it.path("name").asText());
        }
        sb.append(String.join("、", names)).append("\n\n");
    }

    private void appendStats(StringBuilder sb, JsonNode node) {
        JsonNode st = node.path("stats");
        sb.append("知识库现状：攻略 ").append(st.path("strategy").asInt()).append(" 篇，游记 ")
                .append(st.path("travel").asInt()).append(" 篇，目的地 ")
                .append(st.path("destination").asInt()).append(" 个，RAG 切块 ")
                .append(st.path("chunk").asInt()).append(" 块。\n\n");
    }

    // ------------------------------------------------------------------ 小工具

    private static String lastUserQuestion(List<LlmMessage> messages) {
        for (int i = messages.size() - 1; i >= 0; i--) {
            LlmMessage m = messages.get(i);
            if ("user".equals(m.getRole())) {
                return m.getContent();
            }
        }
        return "";
    }

    private static List<LlmMessage> toolMessagesAfterLastUser(List<LlmMessage> messages) {
        int lastUser = -1;
        for (int i = messages.size() - 1; i >= 0; i--) {
            if ("user".equals(messages.get(i).getRole())) {
                lastUser = i;
                break;
            }
        }
        List<LlmMessage> list = new ArrayList<>();
        for (int i = lastUser + 1; i < messages.size(); i++) {
            if ("tool".equals(messages.get(i).getRole()) && messages.get(i).getContent() != null) {
                list.add(messages.get(i));
            }
        }
        return list;
    }

    private JsonNode parse(String json) {
        try {
            return json == null ? null : mapper.readTree(json);
        } catch (Exception e) {
            return null;
        }
    }

    private String quote(String s) {
        try {
            ObjectNode n = mapper.createObjectNode();
            n.put("x", s);
            String raw = n.toString();
            return raw.substring(5, raw.length() - 1);
        } catch (Exception e) {
            return "\"" + s.replace("\"", "\\\"") + "\"";
        }
    }

    private static boolean containsAny(String text, String... words) {
        for (String w : words) {
            if (text.contains(w)) {
                return true;
            }
        }
        return false;
    }

    /** 给测试用：把数组转成纯文本，避免模板里大量判空 */
    @SuppressWarnings("unused")
    private static String join(ArrayNode arr) {
        return arr == null ? "" : arr.toString();
    }
}
