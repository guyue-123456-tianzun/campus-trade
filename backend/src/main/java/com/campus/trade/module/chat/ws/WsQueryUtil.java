package com.campus.trade.module.chat.ws;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * 从 WebSocket 握手 query string 中解析 token（浏览器 WS 不支持自定义请求头）。
 */
public final class WsQueryUtil {

    private WsQueryUtil() {
    }

    public static String extractToken(String queryString) {
        if (queryString == null || queryString.isBlank()) {
            return null;
        }
        for (String pair : queryString.split("&")) {
            int idx = pair.indexOf('=');
            if (idx <= 0) {
                continue;
            }
            String key = pair.substring(0, idx);
            if ("token".equals(key)) {
                String value = pair.substring(idx + 1);
                try {
                    String decoded = URLDecoder.decode(value, StandardCharsets.UTF_8);
                    return decoded.isBlank() ? null : decoded;
                } catch (Exception e) {
                    return null;
                }
            }
        }
        return null;
    }
}
