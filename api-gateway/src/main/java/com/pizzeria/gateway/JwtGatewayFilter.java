package com.pizzeria.gateway;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

@Component
public class JwtGatewayFilter implements GlobalFilter, Ordered {
    private final javax.crypto.SecretKey key;
    public JwtGatewayFilter(@Value("${security.jwt.secret}") String secret) {
        if (secret.getBytes(StandardCharsets.UTF_8).length < 32) throw new IllegalArgumentException("JWT_SECRET debe tener al menos 32 bytes");
        key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @Override public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        var request = exchange.getRequest();
        String path = request.getURI().getPath();
        boolean publicRead = request.getMethod() == HttpMethod.GET
                && (path.equals("/api/pizzas") || path.matches("/api/pizzas/\\d+")
                || path.startsWith("/api/ingredientes"));
        boolean publicRegistration = path.equals("/api/usuarios") && request.getMethod() == HttpMethod.POST
                && request.getHeaders().getFirst("Authorization") == null;
        if (path.equals("/api/auth/login") || publicRegistration || publicRead || HttpMethod.OPTIONS.equals(request.getMethod()))
            return forwardWithoutIdentity(exchange, chain);

        String auth = request.getHeaders().getFirst("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) return reject(exchange, HttpStatus.UNAUTHORIZED);
        try {
            var claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(auth.substring(7)).getPayload();
            String role = claims.get("role", String.class);
            String userId = claims.get("userId", String.class);
            if (role == null || userId == null) return reject(exchange, HttpStatus.UNAUTHORIZED);
            if (path.matches("/api/pedidos/usuario/[^/]+") && !"ADMIN".equals(role)) {
                String requestedOwner = path.substring(path.lastIndexOf('/') + 1);
                if (!userId.equals(requestedOwner)) return reject(exchange, HttpStatus.FORBIDDEN);
            }
            boolean userAdminPath = path.equals("/api/usuarios") && (HttpMethod.GET.equals(request.getMethod()) || HttpMethod.POST.equals(request.getMethod()))
                    || path.matches("/api/usuarios/[^/]+") && HttpMethod.DELETE.equals(request.getMethod());
            boolean userOwnedPath = path.matches("/api/usuarios/[^/]+")
                    && (HttpMethod.GET.equals(request.getMethod()) || HttpMethod.PUT.equals(request.getMethod()));
            if (userOwnedPath && !"ADMIN".equals(role)) {
                String target = path.substring(path.lastIndexOf('/') + 1);
                if (!userId.equals(target)) return reject(exchange, HttpStatus.FORBIDDEN);
            }
            boolean adminPath = userAdminPath || path.startsWith("/api/ingredientes")
                    || path.equals("/api/pizzas/admin")
                    || path.equals("/api/pizzas") && HttpMethod.POST.equals(request.getMethod())
                    || path.matches("/api/pizzas/[^/]+") && !HttpMethod.GET.equals(request.getMethod())
                    || path.equals("/api/pedidos") && HttpMethod.GET.equals(request.getMethod())
                    || path.matches("/api/pedidos/[^/]+(/estado)?") && !path.matches("/api/pedidos/usuario/[^/]+")
                    && !(HttpMethod.GET.equals(request.getMethod()) && path.matches("/api/pedidos/[^/]+"));
            if (adminPath && !"ADMIN".equals(role)) return reject(exchange, HttpStatus.FORBIDDEN);
            var mutated = request.mutate().headers(h -> {
                h.remove("X-User-Id"); h.remove("X-User-Role");
                h.set("X-User-Id", userId); h.set("X-User-Role", role);
            }).build();
            return chain.filter(exchange.mutate().request(mutated).build());
        } catch (RuntimeException e) { return reject(exchange, HttpStatus.UNAUTHORIZED); }
    }
    private Mono<Void> reject(ServerWebExchange exchange, HttpStatus status) {
        exchange.getResponse().setStatusCode(status);
        return exchange.getResponse().setComplete();
    }

    private Mono<Void> forwardWithoutIdentity(ServerWebExchange exchange, GatewayFilterChain chain) {
        var sanitizedRequest = exchange.getRequest().mutate().headers(headers -> {
            headers.remove("X-User-Id");
            headers.remove("X-User-Role");
        }).build();
        return chain.filter(exchange.mutate().request(sanitizedRequest).build());
    }

    @Override public int getOrder() { return -100; }
}
