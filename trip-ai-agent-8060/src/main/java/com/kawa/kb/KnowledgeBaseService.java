package com.kawa.kb;

import com.kawa.config.AiProperties;
import com.kawa.rag.RagDoc;
import com.kawa.rag.RagService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Lazy;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 文档知识库：上传 → 提取正文 → 落库 → 重建索引。
 */
@Slf4j
@Service
public class KnowledgeBaseService {

    /** 单文件最大 30MB（11MB 的 300 页 PDF 也能进） */
    private static final long MAX_SIZE = 30L * 1024 * 1024;

    private final JdbcTemplate jdbc;
    private final DocumentTextExtractor extractor;
    private final RagService ragService;
    private final AiProperties props;

    public KnowledgeBaseService(JdbcTemplate jdbc, DocumentTextExtractor extractor,
                                @Lazy RagService ragService, AiProperties props) {
        this.jdbc = jdbc;
        this.extractor = extractor;
        this.ragService = ragService;
        this.props = props;
    }

    /**
     * 上传并入库。解析成功后立刻重建索引（文档域下才真正生效）。
     */
    public Map<String, Object> upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("请选择文件");
        }
        String name = file.getOriginalFilename();
        if (!extractor.supported(name)) {
            throw new IllegalArgumentException("只支持 pdf / docx / txt / md 格式（.doc 请另存为 .docx）");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new IllegalArgumentException("文件不能超过 30MB");
        }

        long begin = System.currentTimeMillis();
        String text;
        try (InputStream in = file.getInputStream()) {
            text = extractor.extract(in, name);
        } catch (Exception e) {
            log.warn("文档解析失败 {}: {}", name, e.getMessage());
            throw new IllegalStateException("文档解析失败：" + e.getMessage(), e);
        }
        if (text == null || text.length() < 20) {
            throw new IllegalStateException("没有提取到正文（可能是扫描件 / 图片型 PDF）");
        }

        int charCount = text.length();
        Timestamp now = new Timestamp(System.currentTimeMillis());
        jdbc.update("INSERT INTO ai_kb_doc(name,file_type,size_bytes,char_count,chunk_count,status,error_msg,content,content_hash,created_at)"
                        + " VALUES(?,?,?,?,?,?,?,?,?,?)",
                name, extractor.typeOf(name), file.getSize(), charCount, 0, "READY", null,
                text, sha1(text), now);

        Long id = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", id);
        result.put("name", name);
        result.put("charCount", charCount);
        result.put("costMs", System.currentTimeMillis() - begin);

        // 文档域下立刻重建索引；其它域只入库、不参与当前检索
        if ("doc".equalsIgnoreCase(props.getDomain())) {
            Map<String, Object> stat = ragService.rebuild();
            result.put("indexed", true);
            result.put("docCount", stat.get("docCount"));
            result.put("chunkCount", stat.get("chunkCount"));
            Integer chunkCount = (Integer) stat.get("chunkCount");
            jdbc.update("UPDATE ai_kb_doc SET chunk_count = ? WHERE id = ?", chunkCount, id);
        } else {
            result.put("indexed", false);
            result.put("hint", "当前领域是 " + props.getDomain() + "，文档已入库；用 --spring.profiles.active=doc 启动才会被检索");
        }
        log.info("文档入库: {} ({} 字符, {} ms)", name, charCount, result.get("costMs"));
        return result;
    }

    public List<Map<String, Object>> list() {
        // 切块数实时算：重建索引后 ai_kb_doc.chunk_count 不一定是当前值
        return jdbc.queryForList(
                "SELECT d.id, d.name, d.file_type AS fileType, d.size_bytes AS sizeBytes, "
                        + "d.char_count AS charCount, "
                        + "(SELECT COUNT(*) FROM ai_rag_chunk c WHERE c.doc_id = CONCAT('kb:', d.id)) AS chunkCount, "
                        + "d.status, d.error_msg AS errorMsg, d.created_at AS createdAt "
                        + "FROM ai_kb_doc d ORDER BY d.id DESC");
    }

    public boolean delete(long id) {
        int n = jdbc.update("DELETE FROM ai_kb_doc WHERE id = ?", id);
        if (n > 0 && "doc".equalsIgnoreCase(props.getDomain())) {
            ragService.rebuild();
        }
        return n > 0;
    }

    public Map<String, Object> stats() {
        Map<String, Object> map = new LinkedHashMap<>();
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM ai_kb_doc", Long.class);
        Long chars = jdbc.queryForObject("SELECT IFNULL(SUM(char_count),0) FROM ai_kb_doc", Long.class);
        map.put("docCount", total);
        map.put("charCount", chars);
        map.put("domain", props.getDomain());
        return map;
    }

    /** 取一篇文档的正文（给 read_document 工具用） */
    public Map<String, Object> read(long id) {
        List<Map<String, Object>> list = jdbc.queryForList(
                "SELECT id, name, char_count AS charCount, content FROM ai_kb_doc WHERE id = ?", id);
        return list.isEmpty() ? new LinkedHashMap<>() : new LinkedHashMap<>(list.get(0));
    }

    /** 供 RagSource 使用：所有 READY 文档转成 RagDoc */
    public List<RagDoc> loadAsRagDocs() {
        List<RagDoc> docs = new ArrayList<>();
        jdbc.query("SELECT id, name, file_type, char_count, content FROM ai_kb_doc WHERE status = 'READY' ORDER BY id",
                (RowCallbackHandler) rs -> {
                    long id = rs.getLong("id");
                    String name = rs.getString("name");
                    docs.add(RagDoc.builder()
                            .docId("kb:" + id)
                            .docType("kb")
                            .sourceId(id)
                            .title(name)
                            .destName(rs.getString("file_type"))
                            .summary("上传文档，共 " + rs.getInt("char_count") + " 字")
                            .url("/ai/?kb=" + id)
                            .text(rs.getString("content"))
                            .build());
                });
        return docs;
    }

    private static String sha1(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-1");
            byte[] d = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }
}
