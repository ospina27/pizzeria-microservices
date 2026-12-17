package com.pizzeria.gateway;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpMethod;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtGatewayFilterTest {
    private static final String SECRET = "test-secret-with-more-than-32-characters";
    private final JwtGatewayFilter filter = new JwtGatewayFilter(SECRET);

    @Test
    void stripsClientSuppliedIdentityHeadersFromPublicRequests() {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/pizzas")
                .header("X-User-Id", "999")
                .header("X-User-Role", "ADMIN"));
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();

        filter.filter(exchange, next(forwarded)).block();

        assertNull(forwarded.get().getRequest().getHeaders().getFirst("X-User-Id"));
        assertNull(forwarded.get().getRequest().getHeaders().getFirst("X-User-Role"));
    }

    @Test
    void rejectsClientOnAdministratorRoute() {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/usuarios")
                .header("Authorization", "Bearer " + token(12L, "CLIENTE")));

        filter.filter(exchange, ignored -> Mono.error(new AssertionError("request must not reach services"))).block();

        assertEquals(403, exchange.getResponse().getStatusCode().value());
    }

    @Test
    void rejectsProtectedRequestWithoutToken() {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/pedidos")
                .header("X-User-Id", "4")
                .header("X-User-Role", "ADMIN"));

        filter.filter(exchange, ignored -> Mono.error(new AssertionError("request must not reach services"))).block();

        assertEquals(401, exchange.getResponse().getStatusCode().value());
    }

    @Test
    void rejectsTokenSignedWithDifferentSecret() {
        String forged = tokenWithSecret(12L, "CLIENTE", "another-secret-with-more-than-32-chars");
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/pedidos/usuario/12")
                .header("Authorization", "Bearer " + forged));

        filter.filter(exchange, ignored -> Mono.error(new AssertionError("request must not reach services"))).block();

        assertEquals(401, exchange.getResponse().getStatusCode().value());
    }

    @Test
    void rejectsClientOnAdministratorPizzaCatalog() {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.get("/api/pizzas/admin")
                .header("Authorization", "Bearer " + token(12L, "CLIENTE")));

        filter.filter(exchange, ignored -> Mono.error(new AssertionError("request must not reach services"))).block();

        assertEquals(403, exchange.getResponse().getStatusCode().value());
    }

    @Test
    void validatesAdminTokenAndForwardsTrustedIdentity() {
        var exchange = MockServerWebExchange.from(MockServerHttpRequest.method(HttpMethod.GET, "/api/usuarios")
                .header("Authorization", "Bearer " + token(4L, "ADMIN"))
                .header("X-User-Id", "999")
                .header("X-User-Role", "CLIENTE"));
        AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();

        filter.filter(exchange, next(forwarded)).block();

        assertTrue(forwarded.get() != null);
        assertEquals("4", forwarded.get().getRequest().getHeaders().getFirst("X-User-Id"));
        assertEquals("ADMIN", forwarded.get().getRequest().getHeaders().getFirst("X-User-Role"));
    }

    private GatewayFilterChain next(AtomicReference<ServerWebExchange> forwarded) {
        return exchange -> {
            forwarded.set(exchange);
            return Mono.empty();
        };
    }

    private String token(Long userId, String role) {
        return tokenWithSecret(userId, role, SECRET);
    }

    private String tokenWithSecret(Long userId, String role, String secret) {
        var key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder().subject("user@example.com").claim("userId", userId.toString())
                .claim("role", role).signWith(key).compact();
    }
}
