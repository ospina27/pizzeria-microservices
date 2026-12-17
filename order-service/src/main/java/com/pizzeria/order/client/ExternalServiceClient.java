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
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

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
    public UsuarioRef validarYObtenerUsuario(Long usuarioId, String authorization) {
        HttpHeaders headers = new HttpHeaders(); headers.set(HttpHeaders.AUTHORIZATION, authorization);
        ResponseEntity<Map> result = restTemplate.exchange("http://user-service/api/usuarios/" + usuarioId,
                HttpMethod.GET, new HttpEntity<>(headers), Map.class);
        Map<String, Object> response = result.getBody();
        if (response == null || response.get("id") == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado");
        }
        return usuarioRefRepository.findById(usuarioId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
    }

    public UsuarioRef fallbackUsuario(Long usuarioId, String authorization, Throwable ex) {
        propagateBusinessFailure(ex);
        log.warn("Circuit Breaker [userService] activado para usuario {} (causa {})", usuarioId, ex.getClass().getSimpleName());
        return usuarioRefRepository.findById(usuarioId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Servicio de usuarios no disponible"));
    }

    // Valida disponibilidad y precio de la pizza vía Eureka; si falla aplica fallback local.
    @SuppressWarnings("unchecked")
    @CircuitBreaker(name = "menuService", fallbackMethod = "fallbackPizza")
    public PizzaRef validarYObtenerPizza(Long pizzaId, String authorization) {
        HttpHeaders headers = new HttpHeaders(); headers.set(HttpHeaders.AUTHORIZATION, authorization);
        ResponseEntity<Map> result = restTemplate.exchange("http://menu-service/api/pizzas/" + pizzaId,
                HttpMethod.GET, new HttpEntity<>(headers), Map.class);
        Map<String, Object> response = result.getBody();
        if (response == null || response.get("id") == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pizza no encontrada");
        }
        if (Boolean.FALSE.equals(response.get("disponible"))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La pizza seleccionada no está disponible actualmente");
        }
        PizzaRef ref = pizzaRefRepository.findById(pizzaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pizza no encontrada"));
        if (response.get("precio") != null) {
            ref.setPrecio(new BigDecimal(response.get("precio").toString()));
        }
        return ref;
    }

    public PizzaRef fallbackPizza(Long pizzaId, String authorization, Throwable ex) {
        propagateBusinessFailure(ex);
        log.warn("Circuit Breaker [menuService] activado para pizza {} (causa {})", pizzaId, ex.getClass().getSimpleName());
        PizzaRef ref = pizzaRefRepository.findById(pizzaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Servicio de menú no disponible"));
        if (Boolean.FALSE.equals(ref.getDisponible())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La pizza seleccionada no está disponible actualmente");
        }
        return ref;
    }

    private void propagateBusinessFailure(Throwable ex) {
        if (ex instanceof ResponseStatusException statusException) throw statusException;
        if (ex instanceof HttpClientErrorException clientError) {
            throw new ResponseStatusException(clientError.getStatusCode(), "El servicio relacionado rechazó la solicitud", clientError);
        }
    }
}
