package com.kawa.website.website80;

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
 * 静态站点映射：把 src/main/webapp 当成文档根目录直接对外提供。
 *
 * <p>这样做的好处：
 * <ul>
 *     <li>不用把上百 MB 的图片/js 打进 jar，构建快、jar 小；</li>
 *     <li>改页面不用重新打包，刷新浏览器就生效；</li>
 *     <li>内嵌 Tomcat，仍然是一个 java -jar 就启动的独立进程。</li>
 * </ul>
 * 如果要「一个 jar 拷到哪都能跑」，用 {@code mvn -Pbundle package}，页面会被打进 jar 的 static 目录，
 * 这里找不到磁盘目录时会自动回退到 classpath。
 */
@Slf4j
@Configuration
public class StaticSiteConfig implements WebMvcConfigurer {

    @Value("${trip.website.webapp-root:}")
    private String configuredRoot;

    @Value("${trip.website.cache-seconds:0}")
    private long cacheSeconds;

    private Path webappRoot;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        webappRoot = resolveWebappRoot();
        if (webappRoot != null) {
            String location = webappRoot.toUri().toString();
            log.info("用户端静态站点根目录: {}", webappRoot);
            log.info("静态资源映射: /** -> {}", location);
            registry.addResourceHandler("/**")
                    .addResourceLocations(location)
                    .setCachePeriod((int) cacheSeconds);
        } else {
            log.warn("没有找到 src/main/webapp 目录，回退到 classpath:/static/（请用 -Pbundle 打包，"
                    + "或者启动时指定 --trip.website.webapp-root=绝对路径）");
            registry.addResourceHandler("/**")
                    .addResourceLocations("classpath:/static/")
                    .setCachePeriod((int) cacheSeconds);
        }
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("forward:/index.html");
    }

    /** 按优先级找页面根目录：配置 > 当前目录 > 当前目录+模块名 > jar 所在模块 */
    private Path resolveWebappRoot() {
        List<Path> candidates = new ArrayList<>();
        if (configuredRoot != null && !configuredRoot.trim().isEmpty()) {
            candidates.add(Paths.get(configuredRoot.trim()));
        }
        Path cwd = Paths.get("").toAbsolutePath();
        candidates.add(cwd.resolve("src/main/webapp"));
        candidates.add(cwd.resolve("trip-website-80/src/main/webapp"));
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

    /** jar 在 target 下时，返回模块根目录 */
    private Path jarModuleDir() {
        try {
            URI uri = StaticSiteConfig.class.getProtectionDomain().getCodeSource().getLocation().toURI();
            Path codePath = Paths.get(uri).toAbsolutePath();
            Path parent = Files.isDirectory(codePath) ? codePath : codePath.getParent();
            if (parent == null) {
                return null;
            }
            // target/classes 或 xxx.jar 都在 target 下，取它们的上一级即模块根目录
            return "target".equals(String.valueOf(parent.getFileName())) ? parent.getParent() : parent;
        } catch (Exception e) {
            return null;
        }
    }
}
