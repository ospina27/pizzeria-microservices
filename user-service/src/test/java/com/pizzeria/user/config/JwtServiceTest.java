package com.pizzeria.user.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {
    private final String secret = "this-is-a-long-test-secret-with-more-than-32-bytes";

    @Test
    void generatedTokenContainsExpectedIdentityAndRole() {
        JwtService service = new JwtService(secret);

        var claims = service.validar(service.generar(7L, "client@example.com", "CLIENTE"));

        assertEquals("client@example.com", claims.getSubject());
        assertEquals("7", claims.get("userId", String.class));
        assertEquals("CLIENTE", claims.get("role", String.class));
    }

    @Test
    void rejectsTokenSignedWithAnotherSecret() {
        String token = new JwtService(secret).generar(7L, "client@example.com", "CLIENTE");

        assertThrows(RuntimeException.class, () ->
                new JwtService("a-different-secret-with-at-least-32-bytes").validar(token));
    }
}
