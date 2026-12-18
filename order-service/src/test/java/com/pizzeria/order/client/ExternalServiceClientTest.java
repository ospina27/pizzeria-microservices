package com.pizzeria.order.client;

import com.pizzeria.order.entity.PizzaRef;
import com.pizzeria.order.entity.UsuarioRef;
import com.pizzeria.order.repository.PizzaRefRepository;
import com.pizzeria.order.repository.UsuarioRefRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExternalServiceClientTest {
    @Mock RestTemplate restTemplate;
    @Mock UsuarioRefRepository usuarioRepository;
    @Mock PizzaRefRepository pizzaRepository;
    @InjectMocks ExternalServiceClient client;

    @Test
    void networkFailureMayUseExistingUserReferenceAsFallback() {
        var usuario = new UsuarioRef(7L, "Cliente", "c@example.com", "Calle 7");
        when(usuarioRepository.findById(7L)).thenReturn(Optional.of(usuario));

        var fallback = client.fallbackUsuario(7L, "Bearer token", new ResourceAccessException("offline"));

        assertEquals(7L, fallback.getId());
    }

    @Test
    void businessNotFoundDoesNotUseCachedUser() {
        var notFound = new ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "missing");

        assertEquals(notFound, assertThrows(ResponseStatusException.class,
                () -> client.fallbackUsuario(7L, "Bearer token", notFound)));
        verify(usuarioRepository, never()).findById(7L);
    }

    @Test
    void unavailableCachedPizzaCannotBeOrdered() {
        var pizza = new PizzaRef(3L, "Margarita", "MEDIANA", new BigDecimal("20000"), false);
        when(pizzaRepository.findById(3L)).thenReturn(Optional.of(pizza));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> client.fallbackPizza(3L, "Bearer token", new ResourceAccessException("offline")));

        assertEquals(409, error.getStatusCode().value());
    }
}
