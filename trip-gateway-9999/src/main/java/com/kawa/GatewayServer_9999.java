package com.kawa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class GatewayServer_9999 {
    public static void main(String[] args) {
        SpringApplication.run(GatewayServer_9999.class, args);
    }
}