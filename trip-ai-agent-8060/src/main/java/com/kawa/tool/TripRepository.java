package com.kawa.tool;

import com.kawa.config.AiProperties;
import com.kawa.rag.HtmlText;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 面向 AI 场景的业务库只读查询。
 *
 * <p>AI 服务不复制各微服务的 Mapper，只按需读 trip_article 里的攻略/游记/目的地表，
 * 这样它既能独立部署，也不会和业务服务的事务边界纠缠。
 */
@Repository
public class TripRepository {

    private final JdbcTemplate jdbc;
    private final String schema;

    public TripRepository(JdbcTemplate jdbc, AiProperties props) {
        this.jdbc = jdbc;
        String s = props.getSource().getSchema();
        this.schema = s != null && s.matches("[A-Za-z0-9_]+") ? s : "trip_article";
    }

    // ------------------------------------------------------------------ 攻略

    public List<Map<String, Object>> findStrategies(String destName, String keyword, int limit) {
        StringBuilder sql = new StringBuilder("SELECT id, title, sub_title AS subTitle, dest_name AS destName, "
                + "theme_name AS themeName, catalog_name AS catalogName, summary, viewnum, favornum, "
                + "thumbsupnum, replynum, cover_url AS coverUrl, create_time AS createTime "
                + "FROM " + schema + ".strategy WHERE 1=1");
        List<Object> args = new ArrayList<>();
        if (notBlank(destName)) {
            sql.append(" AND dest_name LIKE ?");
            args.add("%" + destName.trim() + "%");
        }
        if (notBlank(keyword)) {
            sql.append(" AND (title LIKE ? OR summary LIKE ? OR theme_name LIKE ? OR catalog_name LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            args.add(like);
            args.add(like);
            args.add(like);
            args.add(like);
        }
        sql.append(" ORDER BY viewnum DESC LIMIT ?");
        args.add(clamp(limit, 1, 50));
        return jdbc.queryForList(sql.toString(), args.toArray());
    }

    public Map<String, Object> getStrategy(long id) {
        List<Map<String, Object>> list = jdbc.queryForList(
                "SELECT s.id, s.title, s.sub_title AS subTitle, s.dest_name AS destName, s.theme_name AS themeName, "
                        + "s.catalog_name AS catalogName, s.summary, s.viewnum, s.favornum, s.thumbsupnum, "
                        + "s.replynum, s.cover_url AS coverUrl, s.create_time AS createTime, c.content "
                        + "FROM " + schema + ".strategy s LEFT JOIN " + schema + ".strategy_content c ON c.id = s.id "
                        + "WHERE s.id = ?", id);
        return plainContent(list);
    }

    // ------------------------------------------------------------------ 游记

    public List<Map<String, Object>> findTravels(String destName, String keyword, int limit) {
        StringBuilder sql = new StringBuilder("SELECT id, title, dest_name AS destName, summary, day, person, "
                + "avg_consume AS avgConsume, author_id AS authorId, viewnum, favornum, thumbsupnum, "
                + "cover_url AS coverUrl, travel_time AS travelTime "
                + "FROM " + schema + ".travel WHERE 1=1");
        List<Object> args = new ArrayList<>();
        if (notBlank(destName)) {
            sql.append(" AND dest_name LIKE ?");
            args.add("%" + destName.trim() + "%");
        }
        if (notBlank(keyword)) {
            sql.append(" AND (title LIKE ? OR summary LIKE ?)");
            args.add("%" + keyword.trim() + "%");
            args.add("%" + keyword.trim() + "%");
        }
        sql.append(" ORDER BY viewnum DESC LIMIT ?");
        args.add(clamp(limit, 1, 50));
        return jdbc.queryForList(sql.toString(), args.toArray());
    }

    public Map<String, Object> getTravel(long id) {
        List<Map<String, Object>> list = jdbc.queryForList(
                "SELECT t.id, t.title, t.dest_name AS destName, t.summary, t.day, t.person, "
                        + "t.avg_consume AS avgConsume, t.author_id AS authorId, t.viewnum, t.favornum, "
                        + "t.thumbsupnum, t.cover_url AS coverUrl, t.travel_time AS travelTime, c.content "
                        + "FROM " + schema + ".travel t LEFT JOIN " + schema + ".travel_content c ON c.id = t.id "
                        + "WHERE t.id = ?", id);
        return plainContent(list);
    }

    // ------------------------------------------------------------------ 目的地 / 榜单 / 统计

    public List<Map<String, Object>> findDestinations(String keyword, int limit) {
        StringBuilder sql = new StringBuilder("SELECT id, name, english, parent_name AS parentName, info "
                + "FROM " + schema + ".destination WHERE 1=1");
        List<Object> args = new ArrayList<>();
        if (notBlank(keyword)) {
            sql.append(" AND (name LIKE ? OR english LIKE ?)");
            args.add("%" + keyword.trim() + "%");
            args.add("%" + keyword.trim() + "%");
        }
        sql.append(" ORDER BY id LIMIT ?");
        args.add(clamp(limit, 1, 100));
        return jdbc.queryForList(sql.toString(), args.toArray());
    }

    /** metric 只允许白名单，避免拼接注入 */
    public List<Map<String, Object>> rankings(String metric, int limit) {
        String col = "viewnum";
        if ("favornum".equals(metric)) {
            col = "favornum";
        } else if ("thumbsupnum".equals(metric)) {
            col = "thumbsupnum";
        } else if ("replynum".equals(metric)) {
            col = "replynum";
        }
        return jdbc.queryForList("SELECT id, title, dest_name AS destName, " + col + " AS metricValue, "
                + "viewnum, favornum, thumbsupnum, replynum FROM " + schema + ".strategy "
                + "ORDER BY " + col + " DESC, id ASC LIMIT ?", clamp(limit, 1, 20));
    }

    public Map<String, Object> counts(long chunkCount) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("strategy", count("strategy"));
        map.put("travel", count("travel"));
        map.put("destination", count("destination"));
        map.put("strategyContent", count("strategy_content"));
        map.put("travelContent", count("travel_content"));
        map.put("chunk", chunkCount);
        return map;
    }

    public long count(String table) {
        String t = table == null ? "" : table.replaceAll("[^A-Za-z0-9_]", "");
        if (t.isEmpty()) {
            return 0;
        }
        try {
            Long v = jdbc.queryForObject("SELECT COUNT(*) FROM " + schema + "." + t, Long.class);
            return v == null ? 0 : v;
        } catch (Exception e) {
            return 0;
        }
    }

    // ------------------------------------------------------------------ 内部

    private Map<String, Object> plainContent(List<Map<String, Object>> list) {
        if (list == null || list.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, Object> row = new LinkedHashMap<>(list.get(0));
        Object content = row.get("content");
        if (content != null) {
            String plain = HtmlText.toPlain(content.toString());
            row.put("content", plain.length() > 3000 ? plain.substring(0, 3000) + "…" : plain);
        }
        return row;
    }

    private static boolean notBlank(String s) {
        return s != null && !s.trim().isEmpty();
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }
}
