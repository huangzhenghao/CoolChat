package com.coolchat.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import org.springframework.web.socket.server.HandshakeInterceptor;
import org.springframework.web.socket.server.support.HttpSessionHandshakeInterceptor;

import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    @Value("${coolchat.websocket.path:/ws/chat}")
    private String wsPath;

    private final com.coolchat.ws.ChatWebSocketHandler chatWebSocketHandler;

    public WebSocketConfig(com.coolchat.ws.ChatWebSocketHandler chatWebSocketHandler) {
        this.chatWebSocketHandler = chatWebSocketHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(chatWebSocketHandler, wsPath)
                .addInterceptors(new TokenHandshakeInterceptor(), new HttpSessionHandshakeInterceptor())
                .setAllowedOrigins("*");
    }

    /**
     * 握手阶段从完整请求 URI（含 query）中提取 token 写入会话属性，
     * 避免 WebSocketSession.getUri() 在 Tomcat 下丢失 query 导致取不到 token。
     */
    private static class TokenHandshakeInterceptor implements HandshakeInterceptor {

        private static final Pattern TOKEN_PATTERN = Pattern.compile("(?:^|&)token=([^&\\s]+)");

        @Override
        public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                       WebSocketHandler wsHandler, Map<String, Object> attributes) {
            String query = request.getURI().getQuery();
            if (query != null) {
                Matcher matcher = TOKEN_PATTERN.matcher(query);
                if (matcher.find()) {
                    attributes.put("token", matcher.group(1));
                }
            }
            return true;
        }

        @Override
        public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Exception exception) {
        }
    }
}
