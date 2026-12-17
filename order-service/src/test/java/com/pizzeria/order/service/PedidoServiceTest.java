package com.pizzeria.order.service;

import com.pizzeria.order.client.ExternalServiceClient;
import com.pizzeria.order.dto.PedidoRequestDTO;
import com.pizzeria.order.entity.Pedido;
import com.pizzeria.order.entity.PizzaRef;
import com.pizzeria.order.entity.UsuarioRef;
import com.pizzeria.order.repository.PedidoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PedidoServiceTest {
    @Mock PedidoRepository repository;
    @Mock ExternalServiceClient externalServiceClient;
    @InjectMocks PedidoService service;

    @Test
    void permitsPendingToOvenTransition() {
        Pedido pedido = pedido("PENDIENTE");
        when(repository.findById(1L)).thenReturn(Optional.of(pedido));
        when(repository.save(pedido)).thenReturn(pedido);

        var updated = service.cambiarEstado(1L, "EN_HORNO");

        assertEquals("EN_HORNO", updated.getEstado());
        verify(repository).save(pedido);
    }

    @Test
    void rejectsTransitionFromDeliveredBackToPending() {
        when(repository.findById(1L)).thenReturn(Optional.of(pedido("ENTREGADO")));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.cambiarEstado(1L, "PENDIENTE"));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        verify(repository, never()).save(org.mockito.ArgumentMatchers.any(Pedido.class));
    }

    @Test
    void customerCannotReadAnotherCustomersOrder() {
        when(repository.findById(1L)).thenReturn(Optional.of(pedido("PENDIENTE")));

        org.junit.jupiter.api.Assertions.assertThrows(org.springframework.security.access.AccessDeniedException.class,
                () -> service.obtenerPorId(1L, 99L, "CLIENTE"));
    }

    @Test
    void customerOrderUsesTrustedOwnerAndBackendCalculatedTotal() {
        var usuario = new UsuarioRef(2L, "Cliente", "c@example.com", "Calle 1");
        var pizza = new PizzaRef(3L, "Margarita", "MEDIANA", new BigDecimal("20000"), true);
        when(externalServiceClient.validarYObtenerUsuario(2L, "Bearer token")).thenReturn(usuario);
        when(externalServiceClient.validarYObtenerPizza(3L, "Bearer token")).thenReturn(pizza);
        when(repository.save(org.mockito.ArgumentMatchers.any(Pedido.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        PedidoRequestDTO dto = new PedidoRequestDTO(99L, 3L, 2, "ENTREGADO", "Calle 2", null);

        var created = service.crear(dto, 2L, "CLIENTE", "Bearer token");

        assertEquals(2L, created.getUsuarioId());
        assertEquals(new BigDecimal("40000"), created.getTotal());
        assertEquals("PENDIENTE", created.getEstado());
        verify(externalServiceClient).validarYObtenerUsuario(2L, "Bearer token");
    }

    private Pedido pedido(String estado) {
        return new Pedido(1L, new UsuarioRef(2L, "Cliente", "c@example.com", "Calle 1"),
                new PizzaRef(3L, "Margarita", "MEDIANA", new BigDecimal("20000"), true),
                1, new BigDecimal("20000"), estado, "Calle 1", null, LocalDateTime.now());
    }
}
