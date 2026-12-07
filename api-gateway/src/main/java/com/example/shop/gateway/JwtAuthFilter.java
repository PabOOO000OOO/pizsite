package com.example.shop.gateway;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * Единая точка проверки JWT. Для защищённых маршрутов без валидного токена возвращает 401,
 * иначе передаёт сервисам данные пользователя в заголовках X-User-*.
 * Заголовки X-User-*, пришедшие от клиента, всегда отбрасываются (защита от подделки).
 */
@Component
public class JwtAuthFilter implements GlobalFilter, Ordered {
    private static final Logger log = LoggerFactory.getLogger(JwtAuthFilter.class);
    private static final List<String> PUBLIC_PREFIXES = List.of(
            "/api/auth/", "/docs/", "/swagger-ui", "/v3/api-docs", "/webjars/", "/actuator", "/fallback/");
    private static final List<String> PUBLIC_GET_PREFIXES = List.of("/api/products", "/api/categories");

    private final SecretKey key;

    public JwtAuthFilter(@Value("${jwt.secret}") String secret) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().value();
        String requestId = request.getHeaders().getFirst("X-Request-Id");
        if (requestId == null || requestId.isBlank()) requestId = UUID.randomUUID().toString().substring(0, 8);
        final String rid = requestId;

        ServerHttpRequest.Builder builder = request.mutate().headers(h -> {
            h.remove("X-User-Id");
            h.remove("X-User-Name");
            h.remove("X-User-Role");
            h.set("X-Request-Id", rid);
        });
        exchange.getResponse().getHeaders().set("X-Request-Id", rid);

        String auth = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (auth != null && auth.startsWith("Bearer ")) {
            try {
                Claims c = Jwts.parser().verifyWith(key).build()
                        .parseSignedClaims(auth.substring(7)).getPayload();
                String uid = String.valueOf(c.get("uid", Integer.class));
                String role = c.get("role", String.class);
                builder.headers(h -> {
                    h.set("X-User-Id", uid);
                    h.set("X-User-Name", c.getSubject());
                    h.set("X-User-Role", role);
                });
            } catch (JwtException | IllegalArgumentException e) {
                log.warn("[{}] Invalid JWT for {} {}: {}", rid, request.getMethod(), path, e.getMessage());
                return unauthorized(exchange, "Invalid or expired token");
            }
        } else if (!isPublic(request.getMethod(), path)) {
            log.warn("[{}] No token for protected {} {}", rid, request.getMethod(), path);
            return unauthorized(exchange, "Authentication required");
        }

        long start = System.currentTimeMillis();
        log.info("[{}] {} {} -> routing", rid, request.getMethod(), path);
        return chain.filter(exchange.mutate().request(builder.build()).build())
                .doFinally(s -> log.info("[{}] {} {} <- {} ({} ms)", rid, request.getMethod(), path,
                        exchange.getResponse().getStatusCode(), System.currentTimeMillis() - start));
    }

    private boolean isPublic(HttpMethod method, String path) {
        if (PUBLIC_PREFIXES.stream().anyMatch(path::startsWith)) return true;
        return HttpMethod.GET.equals(method) && PUBLIC_GET_PREFIXES.stream().anyMatch(path::startsWith);
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        var response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] body = ("{\"status\":401,\"error\":\"Unauthorized\",\"message\":\"" + message + "\"}")
                .getBytes(StandardCharsets.UTF_8);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(body)));
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
