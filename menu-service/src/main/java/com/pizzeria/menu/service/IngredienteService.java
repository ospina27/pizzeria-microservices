package com.pizzeria.menu.service;

import com.pizzeria.menu.dto.IngredienteRequestDTO;
import com.pizzeria.menu.dto.IngredienteResponseDTO;
import com.pizzeria.menu.entity.Ingrediente;
import com.pizzeria.menu.entity.Pizza;
import com.pizzeria.menu.repository.IngredienteRepository;
import com.pizzeria.menu.repository.PizzaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

// Lógica de negocio para ingredientes y extras por pizza.
@Service
@RequiredArgsConstructor
public class IngredienteService {

    private final IngredienteRepository ingredienteRepository;
    private final PizzaRepository pizzaRepository;

    @Transactional(readOnly = true)
    public List<IngredienteResponseDTO> listarTodos() {
        return ingredienteRepository.findAll().stream().map(this::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public List<IngredienteResponseDTO> listarPorPizza(Long pizzaId) {
        return ingredienteRepository.findByPizzaId(pizzaId).stream().map(this::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public IngredienteResponseDTO obtenerPorId(Long id) {
        Ingrediente ing = ingredienteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Ingrediente no encontrado con id: " + id));
        return toDTO(ing);
    }

    @Transactional
    public IngredienteResponseDTO crear(IngredienteRequestDTO dto) {
        Pizza pizza = pizzaRepository.findById(dto.getPizzaId())
                .orElseThrow(() -> new IllegalArgumentException("Pizza no encontrada con id: " + dto.getPizzaId()));

        Ingrediente ing = new Ingrediente();
        ing.setNombre(dto.getNombre());
        ing.setEsExtra(dto.getEsExtra() != null ? dto.getEsExtra() : false);
        ing.setCostoAdicional(dto.getCostoAdicional() != null ? dto.getCostoAdicional() : BigDecimal.ZERO);
        ing.setDisponible(dto.getDisponible() != null ? dto.getDisponible() : true);
        ing.setPizza(pizza);
        return toDTO(ingredienteRepository.save(ing));
    }

    @Transactional
    public IngredienteResponseDTO actualizar(Long id, IngredienteRequestDTO dto) {
        Ingrediente ing = ingredienteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Ingrediente no encontrado con id: " + id));
        Pizza pizza = pizzaRepository.findById(dto.getPizzaId())
                .orElseThrow(() -> new IllegalArgumentException("Pizza no encontrada con id: " + dto.getPizzaId()));

        ing.setNombre(dto.getNombre());
        if (dto.getEsExtra() != null) ing.setEsExtra(dto.getEsExtra());
        if (dto.getCostoAdicional() != null) ing.setCostoAdicional(dto.getCostoAdicional());
        if (dto.getDisponible() != null) ing.setDisponible(dto.getDisponible());
        ing.setPizza(pizza);
        return toDTO(ingredienteRepository.save(ing));
    }

    @Transactional
    public void eliminar(Long id) {
        if (!ingredienteRepository.existsById(id)) {
            throw new IllegalArgumentException("Ingrediente no encontrado con id: " + id);
        }
        ingredienteRepository.deleteById(id);
    }

    private IngredienteResponseDTO toDTO(Ingrediente i) {
        return new IngredienteResponseDTO(
                i.getId(), i.getNombre(), i.getEsExtra(), i.getCostoAdicional(),
                i.getDisponible(), i.getPizza().getId(), i.getPizza().getNombre()
        );
    }
}
