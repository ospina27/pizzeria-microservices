package com.pizzeria.menu.service;

import com.pizzeria.menu.dto.IngredienteRequestDTO;
import com.pizzeria.menu.repository.IngredienteRepository;
import com.pizzeria.menu.repository.PizzaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IngredienteServiceTest {
    @Mock IngredienteRepository ingredientRepository;
    @Mock PizzaRepository pizzaRepository;
    @InjectMocks IngredienteService service;

    @Test
    void duplicateIngredientNameForPizzaReturnsConflictWithoutSaving() {
        when(ingredientRepository.existsByNombreIgnoreCaseAndPizzaId("Mozzarella", 3L)).thenReturn(true);
        IngredienteRequestDTO dto = new IngredienteRequestDTO("Mozzarella", false,
                BigDecimal.ZERO, true, 3L);

        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> service.crear(dto));

        assertEquals(409, error.getStatusCode().value());
        verify(ingredientRepository, never()).save(any());
        verify(pizzaRepository, never()).findById(3L);
    }
}
