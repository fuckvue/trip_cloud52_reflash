package com.kawa;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 启用 Spring 任务调度
 */
@EnableScheduling
@MapperScan("com.kawa.mapper")
@SpringBootApplication
@EnableFeignClients
public class DataApplication_8030 {

    public static void main(String[] args) {
        SpringApplication.run(DataApplication_8030.class, args);
    }
}
