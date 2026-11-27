package com.kawa.controller;

import com.kawa.utils.R;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * 评论配图上传。
 *
 * <p>评论内容里允许带 <code>&lt;img&gt;</code>（前端用 v-html 渲染），
 * 图片存在评论服务本地磁盘，通过 {@code /comments/images/**} 静态映射对外提供。
 *
 * <p>经过网关访问的地址形如：
 * {@code http://127.0.0.1:9999/comment/comments/images/xxx.jpg}
 */
@Slf4j
@RestController
@RequestMapping("/comments")
public class CommentImageController {

    /** 允许的图片后缀 */
    private static final List<String> ALLOWED = Arrays.asList("jpg", "jpeg", "png", "gif", "webp");

    /** 单张最大 5MB */
    private static final long MAX_SIZE = 5 * 1024 * 1024L;

    @Value("${comment.upload.dir:uploads/comments}")
    private String uploadDir;

    /**
     * 上传一张评论配图
     *
     * <pre>
     * curl -X POST http://127.0.0.1:9999/comment/comments/upload -F "file=@a.jpg"
     * </pre>
     *
     * @return {name, url} —— url 是相对于评论服务的路径，前端拼上网关地址即可
     */
    @PostMapping("/upload")
    public R<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return R.error(R.CODE_ERROR_PARAM, "请选择图片");
        }
        if (file.getSize() > MAX_SIZE) {
            return R.error(R.CODE_ERROR_PARAM, "图片不能超过 5MB");
        }
        String original = file.getOriginalFilename();
        String ext = StringUtils.getFilenameExtension(original);
        ext = ext == null ? "jpg" : ext.toLowerCase(Locale.ROOT);
        if (!ALLOWED.contains(ext)) {
            return R.error(R.CODE_ERROR_PARAM, "只支持 jpg / png / gif / webp");
        }

        try {
            String name = UUID.randomUUID().toString().replace("-", "") + "." + ext;
            Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
            Files.createDirectories(dir);
            Path target = dir.resolve(name).normalize();
            if (!target.startsWith(dir)) {
                return R.error(R.CODE_ERROR_PARAM, "非法的文件名");
            }
            file.transferTo(target.toFile());

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("name", name);
            data.put("url", "/comments/images/" + name);
            data.put("size", file.getSize());
            log.info("评论配图上传成功: {} ({} bytes)", name, file.getSize());
            return R.ok(data);
        } catch (Exception e) {
            log.warn("评论配图上传失败: {}", e.getMessage());
            return R.error(R.CODE_ERROR, "图片上传失败");
        }
    }
}
