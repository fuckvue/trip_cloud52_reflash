package com.kawa.rag.source;

import com.kawa.config.AiProperties;
import com.kawa.rag.HtmlText;
import com.kawa.rag.RagDoc;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 攻略语料（旅游领域）
 */
@Slf4j
@Component
public class StrategyRagSource implements RagSource {

    private final JdbcTemplate jdbc;
    private final AiProperties props;

    public StrategyRagSource(JdbcTemplate jdbc, AiProperties props) {
        this.jdbc = jdbc;
        this.props = props;
    }

    @Override
    public String name() {
        return "strategy";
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
        String sql = "SELECT s.id, s.title, s.sub_title, s.summary, s.dest_name, s.theme_name, "
                + "s.catalog_name, c.content "
                + "FROM " + schema + ".strategy s LEFT JOIN " + schema + ".strategy_content c ON c.id = s.id";
        jdbc.query(sql, (RowCallbackHandler) rs -> {
            StringBuilder text = new StringBuilder();
            append(text, rs.getString("title"));
            append(text, rs.getString("sub_title"));
            append(text, rs.getString("dest_name"));
            append(text, rs.getString("theme_name"));
            append(text, rs.getString("catalog_name"));
            append(text, rs.getString("summary"));
            append(text, HtmlText.toPlain(rs.getString("content")));
            docs.add(RagDoc.builder()
                    .docId("strategy:" + rs.getLong("id"))
                    .docType("strategy")
                    .sourceId(rs.getLong("id"))
                    .title(rs.getString("title"))
                    .destName(rs.getString("dest_name"))
                    .summary(rs.getString("summary"))
                    .url("/views/strategy/detail.html?id=" + rs.getLong("id"))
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
