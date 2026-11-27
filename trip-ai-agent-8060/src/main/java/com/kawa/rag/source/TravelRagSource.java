package com.kawa.rag.source;

import com.kawa.config.AiProperties;
import com.kawa.rag.HtmlText;
import com.kawa.rag.RagDoc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 游记语料（旅游领域）
 */
@Component
public class TravelRagSource implements RagSource {

    private final JdbcTemplate jdbc;
    private final AiProperties props;

    public TravelRagSource(JdbcTemplate jdbc, AiProperties props) {
        this.jdbc = jdbc;
        this.props = props;
    }

    @Override
    public String name() {
        return "travel";
    }

    @Override
    public boolean enabled() {
        String d = props.getDomain();
        return d == null || d.trim().isEmpty() || "travel".equalsIgnoreCase(d.trim());
    }

    @Override
    public List<RagDoc> load() {
        List<RagDoc> docs = new ArrayList<>();
        String schema = props.getSource().getSchema();
        String sql = "SELECT t.id, t.title, t.summary, t.dest_name, t.day, t.person, t.avg_consume, c.content "
                + "FROM " + schema + ".travel t LEFT JOIN " + schema + ".travel_content c ON c.id = t.id";
        jdbc.query(sql, (RowCallbackHandler) rs -> {
            StringBuilder text = new StringBuilder();
            append(text, rs.getString("title"));
            append(text, rs.getString("dest_name"));
            append(text, rs.getString("summary"));
            append(text, "行程天数：" + rs.getObject("day") + " 天");
            append(text, "出行人数：" + rs.getObject("person"));
            append(text, "人均花费：" + rs.getObject("avg_consume"));
            append(text, HtmlText.toPlain(rs.getString("content")));
            docs.add(RagDoc.builder()
                    .docId("travel:" + rs.getLong("id"))
                    .docType("travel")
                    .sourceId(rs.getLong("id"))
                    .title(rs.getString("title"))
                    .destName(rs.getString("dest_name"))
                    .summary(rs.getString("summary"))
                    .url("/views/travel/detail.html?id=" + rs.getLong("id"))
                    .text(text.toString())
                    .build());
        });
        return docs;
    }

    private static void append(StringBuilder sb, String line) {
        if (line != null && !line.trim().isEmpty()) {
            sb.append(line.trim()).append('\n');
        }
    }
}
