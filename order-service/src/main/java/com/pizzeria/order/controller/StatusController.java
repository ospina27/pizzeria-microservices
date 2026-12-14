package com.pizzeria.order.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

// Respuesta informativa en la raíz del servicio.
@RestController
public class StatusController {

    @GetMapping("/")
    public Map<String, Object> status() {
        return Map.of(
                "servicio", "order-service",
                "estado", "UP",
                "endpoints", List.of("/api/pedidos", "/actuator/health", "/actuator/circuitbreakers")
        );
    }
}
