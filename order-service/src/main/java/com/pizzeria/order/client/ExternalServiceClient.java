package com.pizzeria.order.client;

import com.pizzeria.order.entity.PizzaRef;
import com.pizzeria.order.entity.UsuarioRef;
import com.pizzeria.order.repository.PizzaRefRepository;
import com.pizzeria.order.repository.UsuarioRefRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.util.Map;

// Cliente HTTP hacia user-service y menu-service protegido con Resilience4j Circuit Breaker.
@Slf4j
@Component
@RequiredArgsConstructor
public class ExternalServiceClient {

    private final RestTemplate restTemplate;
    private final UsuarioRefRepository usuarioRefRepository;
    private final PizzaRefRepository pizzaRefRepository;

    // Valida la existencia del usuario vía Eureka; si falla aplica fallback local.
    @SuppressWarnings("unchecked")
    @CircuitBreaker(name = "userService", fallbackMethod = "fallbackUsuario")
    public UsuarioRef validarYObtenerUsuario(Long usuarioId) {
        Map<String, Object> response = restTemplate.getForObject(
                "http://user-service/api/usuarios/" + usuarioId, Map.class);
        if (response == null || response.get("id") == null) {
            throw new IllegalArgumentException("Usuario no encontrado con id: " + usuarioId);
        }
        return usuarioRefRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado en BD con id: " + usuarioId));
    }

    public UsuarioRef fallbackUsuario(Long usuarioId, Throwable ex) {
        log.warn("Circuit Breaker [userService] activado para usuario {}: {}", usuarioId, ex.getMessage());
        return usuarioRefRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Servicio de usuarios no disponible y usuario no encontrado: " + usuarioId));
    }

    // Valida disponibilidad y precio de la pizza vía Eureka; si falla aplica fallback local.
    @SuppressWarnings("unchecked")
    @CircuitBreaker(name = "menuService", fallbackMethod = "fallbackPizza")
    public PizzaRef validarYObtenerPizza(Long pizzaId) {
        Map<String, Object> response = restTemplate.getForObject(
                "http://menu-service/api/pizzas/" + pizzaId, Map.class);
        if (response == null || response.get("id") == null) {
            throw new IllegalArgumentException("Pizza no encontrada con id: " + pizzaId);
        }
        if (Boolean.FALSE.equals(response.get("disponible"))) {
            throw new IllegalArgumentException("La pizza seleccionada no está disponible actualmente");
        }
        PizzaRef ref = pizzaRefRepository.findById(pizzaId)
                .orElseThrow(() -> new IllegalArgumentException("Pizza no encontrada en BD con id: " + pizzaId));
        if (response.get("precio") != null) {
            ref.setPrecio(new BigDecimal(response.get("precio").toString()));
        }
        return ref;
    }

    public PizzaRef fallbackPizza(Long pizzaId, Throwable ex) {
        log.warn("Circuit Breaker [menuService] activado para pizza {}: {}", pizzaId, ex.getMessage());
        PizzaRef ref = pizzaRefRepository.findById(pizzaId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Servicio de menú no disponible y pizza no encontrada: " + pizzaId));
        if (Boolean.FALSE.equals(ref.getDisponible())) {
            throw new IllegalArgumentException("La pizza seleccionada no está disponible actualmente");
        }
        return ref;
    }
}
