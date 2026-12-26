package com.campus.trade.config;

import com.campus.trade.module.chat.ws.ChatEndpoint;
import com.campus.trade.module.chat.ws.WsAuthFilter;
import jakarta.websocket.server.ServerEndpointConfig;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.web.socket.server.standard.ServerEndpointExporter;
import org.springframework.web.socket.server.standard.ServerEndpointRegistration;

/**
 * 原生 WebSocket 端点注册（spec §13.1 / §6.6）：
 * - 必须手动注册 ServerEndpointExporter Bean（内嵌 Tomcat 不会自动扫描 @ServerEndpoint）；
 * - 使用 ServerEndpointRegistration 以编程方式注册 /ws/chat（端点由 Spring BeanFactory 创建）；
 * - /ws/* 走 WsAuthFilter 握手鉴权（401/403 拒绝握手）。
 */
@Configuration
public class WebSocketConfig {

    @Bean
    public ServerEndpointExporter serverEndpointExporter() {
        return new ServerEndpointExporter();
    }

    @Bean
    public ServerEndpointConfig chatEndpointRegistration() {
        return new ServerEndpointRegistration("/ws/chat", ChatEndpoint.class);
    }

    @Bean
    public FilterRegistrationBean<WsAuthFilter> wsAuthFilterRegistration(WsAuthFilter wsAuthFilter) {
        FilterRegistrationBean<WsAuthFilter> bean = new FilterRegistrationBean<>(wsAuthFilter);
        bean.addUrlPatterns("/ws/*");
        bean.setName("wsAuthFilter");
        bean.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return bean;
    }
}
