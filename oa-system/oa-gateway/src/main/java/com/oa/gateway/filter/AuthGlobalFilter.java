package com.oa.gateway.filter;

import com.oa.common.utils.JwtUtils;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

@Slf4j
@Component
public class AuthGlobalFilter implements GlobalFilter, Ordered {

    private static final List<String> WHITE_LIST = Arrays.asList(
            "/auth/login", "/auth/register", "/auth/refresh",
            "/actuator/health"
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();

        // 白名单放行
        if (WHITE_LIST.stream().anyMatch(path::startsWith)) {
            return chain.filter(exchange);
        }

        // 获取Token
        String token = exchange.getRequest().getHeaders().getFirst("Authorization");
        if (token == null || !token.startsWith("Bearer ")) {
            return unauthorized(exchange.getResponse(), "未授权访问，请先登录");
        }

        try {
            Claims claims = JwtUtils.parseToken(token.replace("Bearer ", ""));
            String userId = String.valueOf(claims.get("userId"));
            String username = claims.get("username", String.class);
            String role = claims.get("role", String.class);
            String position = claims.get("position", String.class);
            Object companyIdRaw = claims.get("companyId");
            Object deptIdRaw = claims.get("deptId");
            String companyId = (companyIdRaw != null && !companyIdRaw.toString().equals("0")) ? companyIdRaw.toString() : "";
            String deptId = (deptIdRaw != null && !deptIdRaw.toString().equals("0")) ? deptIdRaw.toString() : "";
            // 传递用户信息到下游服务
            exchange.getRequest().mutate()
                    .header("X-User-Id", userId)
                    .header("X-User-Name", username != null ? username : "")
                    .header("X-User-Role", role != null ? role : "user")
                    .header("X-User-Position", position != null ? position : "")
                    .header("X-User-CompanyId", companyId)
                    .header("X-User-DeptId", deptId);
        } catch (Exception e) {
            log.warn("Token校验失败: {}", e.getMessage());
            return unauthorized(exchange.getResponse(), "Token无效或已过期");
        }

        return chain.filter(exchange);
    }

    private Mono<Void> unauthorized(ServerHttpResponse response, String message) {
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = "{\"code\":401,\"message\":\"" + message + "\",\"timestamp\":" + System.currentTimeMillis() + "}";
        DataBuffer buffer = response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    @Override
    public int getOrder() {
        return -100;
    }
}