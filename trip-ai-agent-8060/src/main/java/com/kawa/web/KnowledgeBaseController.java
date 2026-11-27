package com.kawa.web;

import com.kawa.kb.KnowledgeBaseService;
import com.kawa.utils.R;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 文档知识库接口：上传 Word/PDF 增加知识库。
 *
 * <pre>
 * curl -X POST http://127.0.0.1:8063/ai/kb/upload -F "file=@Java面试题.pdf"
 * curl http://127.0.0.1:8063/ai/kb/list
 * </pre>
 */
@Slf4j
@RestController
@RequestMapping("/ai/kb")
public class KnowledgeBaseController {

    private final KnowledgeBaseService kb;

    public KnowledgeBaseController(KnowledgeBaseService kb) {
        this.kb = kb;
    }

    /** 上传并建索引 */
    @PostMapping("/upload")
    public R<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) {
        try {
            return R.ok(kb.upload(file));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return R.error(R.CODE_ERROR_PARAM, e.getMessage());
        } catch (Exception e) {
            log.warn("文档上传失败: {}", e.getMessage());
            return R.error(R.CODE_ERROR, "上传失败：" + e.getMessage());
        }
    }

    /** 文档列表 */
    @GetMapping("/list")
    public R<List<Map<String, Object>>> list() {
        return R.ok(kb.list());
    }

    /** 删除文档（会重建索引） */
    @DeleteMapping("/delete/{id}")
    public R<Boolean> delete(@PathVariable long id) {
        return R.ok(kb.delete(id));
    }

    /** 知识库概况 */
    @GetMapping("/stats")
    public R<Map<String, Object>> stats() {
        return R.ok(kb.stats());
    }
}
