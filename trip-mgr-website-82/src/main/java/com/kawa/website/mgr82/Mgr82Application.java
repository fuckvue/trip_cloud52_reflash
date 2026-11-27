package com.kawa.website.mgr82;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 运营后台站点启动类（82）
 */
@Slf4j
@SpringBootApplication
public class Mgr82Application {

    public static void main(String[] args) {
        SpringApplication.run(Mgr82Application.class, args);
        log.info("运营后台站点已启动: http://127.0.0.1:82/");
    }
}
