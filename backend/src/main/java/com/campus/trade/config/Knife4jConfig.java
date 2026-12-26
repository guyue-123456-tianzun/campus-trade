package com.campus.trade.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Knife4j / OpenAPI 文档配置：/doc.html 可直接打开接口全景。
 */
@Configuration
public class Knife4jConfig {

    @Bean
    public OpenAPI campusTradeOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("校园二手交易管理系统 API")
                .description("单件商品 + 担保交易 + 当面交付；统一响应体 { code, message, data, traceId }，错误码分段见规范 §11.4。")
                .version("0.1.0"));
    }
}
