package com.kawa;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import com.kawa.config.AiProperties;

/**
 * AI 智能体服务启动类（端口 8060）
 *
 * <p>对外提供三类能力：
 * <ul>
 *     <li>REST：/ai/chat、/ai/rag/**  （给页面 / 网关调用）</li>
 *     <li>MCP ：/mcp （Streamable HTTP）、/sse + /message （老版 HTTP+SSE）</li>
 *     <li>UI  ：/ai/ （内置一个聊天页面，方便演示）</li>
 * </ul>
 */
@Slf4j
@SpringBootApplication
@EnableConfigurationProperties(AiProperties.class)
public class AiApplication_8060 {

    public static void main(String[] args) {
        SpringApplication.run(AiApplication_8060.class, args);
        log.info("==========================================================");
        log.info(" trip-ai-agent-8060 启动完成");
        log.info(" 聊天页面 : http://127.0.0.1:8060/ai/");
        log.info(" 聊天接口 : POST http://127.0.0.1:8060/ai/chat");
        log.info(" RAG 检索 : GET  http://127.0.0.1:8060/ai/rag/search?q=广州");
        log.info(" MCP 端点 : POST http://127.0.0.1:8060/mcp");
        log.info("==========================================================");
    }
}
