package com.pizzeria.menu.service;

import com.pizzeria.menu.dto.PizzaRequestDTO;
import com.pizzeria.menu.repository.PizzaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PizzaServiceTest {
    @Mock PizzaRepository repository;
    @InjectMocks PizzaService service;

    @Test
    void duplicatePizzaNameReturnsConflictWithoutSaving() {
        when(repository.existsByNombreIgnoreCase("Margarita")).thenReturn(true);
        PizzaRequestDTO dto = new PizzaRequestDTO("Margarita", "Tomate y queso", "MEDIANA",
                new BigDecimal("20000"), true, null);

        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> service.crear(dto));

        assertEquals(409, error.getStatusCode().value());
        verify(repository, never()).save(any());
    }

    @Test
    void deletingPizzaMarksItUnavailableWithoutRemovingItsRecord() {
        var pizza = new com.pizzeria.menu.entity.Pizza();
        pizza.setId(9L);
        pizza.setDisponible(true);
        when(repository.findById(9L)).thenReturn(java.util.Optional.of(pizza));
        when(repository.save(pizza)).thenReturn(pizza);

        service.eliminar(9L);

        assertFalse(pizza.getDisponible());
        verify(repository).save(pizza);
        verify(repository, never()).deleteById(9L);
    }
}
