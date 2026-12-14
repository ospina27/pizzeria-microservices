package com.pizzeria.gateway;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

// Endpoint informativo del Gateway para ver la info desde el navegador
@RestController
public class GatewayStatusController {

    @GetMapping("/")
    public Mono<Map<String, Object>> status() {
        return Mono.just(Map.of(
                "servicio", "api-gateway",
                "estado", "UP",
                "frontend", "http://localhost:3000",
                "rutas", List.of(
                        "/api/usuarios",
                        "/api/auth/login",
                        "/api/pizzas",
                        "/api/ingredientes",
                        "/api/pedidos"
                )
        ));
    }
}
