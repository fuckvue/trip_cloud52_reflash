package com.kawa.website.mgr82;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * 运营后台的静态站点映射，逻辑同用户端：默认从磁盘的 src/main/webapp 提供页面，
 * 用 -Pbundle 打包时回退到 classpath。
 */
@Slf4j
@Configuration
public class StaticSiteConfig implements WebMvcConfigurer {

    @Value("${trip.website.webapp-root:}")
    private String configuredRoot;

    @Value("${trip.website.cache-seconds:0}")
    private long cacheSeconds;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path webappRoot = resolveWebappRoot();
        if (webappRoot != null) {
            log.info("运营后台静态站点根目录: {}", webappRoot);
            registry.addResourceHandler("/**")
                    .addResourceLocations(webappRoot.toUri().toString())
                    .setCachePeriod((int) cacheSeconds);
        } else {
            log.warn("没有找到 src/main/webapp 目录，回退到 classpath:/static/");
            registry.addResourceHandler("/**")
                    .addResourceLocations("classpath:/static/")
                    .setCachePeriod((int) cacheSeconds);
        }
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("forward:/index.html");
    }

    private Path resolveWebappRoot() {
        List<Path> candidates = new ArrayList<>();
        if (configuredRoot != null && !configuredRoot.trim().isEmpty()) {
            candidates.add(Paths.get(configuredRoot.trim()));
        }
        Path cwd = Paths.get("").toAbsolutePath();
        candidates.add(cwd.resolve("src/main/webapp"));
        candidates.add(cwd.resolve("trip-mgr-website-82/src/main/webapp"));
        Path moduleDir = jarModuleDir();
        if (moduleDir != null) {
            candidates.add(moduleDir.resolve("src/main/webapp"));
        }
        for (Path p : candidates) {
            if (Files.isDirectory(p) && Files.exists(p.resolve("index.html"))) {
                return p.normalize();
            }
        }
        return null;
    }

    private Path jarModuleDir() {
        try {
            URI uri = StaticSiteConfig.class.getProtectionDomain().getCodeSource().getLocation().toURI();
            Path codePath = Paths.get(uri).toAbsolutePath();
            Path parent = Files.isDirectory(codePath) ? codePath : codePath.getParent();
            if (parent == null) {
                return null;
            }
            return "target".equals(String.valueOf(parent.getFileName())) ? parent.getParent() : parent;
        } catch (Exception e) {
            return null;
        }
    }
}
