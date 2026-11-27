package com.kawa.website.website80;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 用户端站点启动类（80）
 *
 * <p>替代原来的 {@code mvn tomcat7:run}：
 * <pre>
 *   mvn -pl trip-website-80 -am spring-boot:run
 *   java -jar trip-website-80/target/trip-website-80.jar
 * </pre>
 */
@Slf4j
@SpringBootApplication
public class Website80Application {

    public static void main(String[] args) {
        SpringApplication.run(Website80Application.class, args);
        log.info("用户端站点已启动: http://127.0.0.1:80/");
    }
}
