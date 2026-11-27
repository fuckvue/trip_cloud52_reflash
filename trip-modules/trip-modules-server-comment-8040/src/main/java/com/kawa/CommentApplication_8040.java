package com.kawa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;

@SpringBootApplication(exclude = {DataSourceAutoConfiguration.class})
public class CommentApplication_8040 {

    public static void main(String[] args) {
        SpringApplication.run(CommentApplication_8040.class, args);
    }

}