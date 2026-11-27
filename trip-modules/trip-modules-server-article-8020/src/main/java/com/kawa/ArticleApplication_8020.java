package com.kawa;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@EnableFeignClients
@MapperScan("com.kawa.mapper")
@SpringBootApplication
public class ArticleApplication_8020 {

    public static void main(String[] args) {
        SpringApplication.run(ArticleApplication_8020.class, args);
    }

}