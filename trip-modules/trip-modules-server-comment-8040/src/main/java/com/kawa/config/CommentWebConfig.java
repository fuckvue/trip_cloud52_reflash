package com.kawa.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 把评论配图的目录映射成静态资源，路径 /comments/images/**。
 */
@Configuration
public class CommentWebConfig implements WebMvcConfigurer {

    @Value("${comment.upload.dir:uploads/comments}")
    private String uploadDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path dir = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(dir);
        } catch (Exception ignored) {
            // 目录建不出来也不影响启动，上传时会再报错
        }
        registry.addResourceHandler("/comments/images/**")
                .addResourceLocations(dir.toUri().toString())
                .setCachePeriod(3600);
    }
}
