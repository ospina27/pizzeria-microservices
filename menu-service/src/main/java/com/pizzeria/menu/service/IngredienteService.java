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
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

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
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ingrediente no encontrado"));
        return toDTO(ing);
    }

    @Transactional
    public IngredienteResponseDTO crear(IngredienteRequestDTO dto) {
        if (ingredienteRepository.existsByNombreIgnoreCaseAndPizzaId(dto.getNombre().trim(), dto.getPizzaId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un ingrediente con ese nombre para esta pizza");
        }
        Pizza pizza = pizzaRepository.findById(dto.getPizzaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pizza no encontrada"));

        Ingrediente ing = new Ingrediente();
        ing.setNombre(dto.getNombre().trim());
        ing.setEsExtra(dto.getEsExtra() != null ? dto.getEsExtra() : false);
        ing.setCostoAdicional(dto.getCostoAdicional() != null ? dto.getCostoAdicional() : BigDecimal.ZERO);
        ing.setDisponible(dto.getDisponible() != null ? dto.getDisponible() : true);
        pizza.addIngrediente(ing);
        return toDTO(ingredienteRepository.save(ing));
    }

    @Transactional
    public IngredienteResponseDTO actualizar(Long id, IngredienteRequestDTO dto) {
        Ingrediente ing = ingredienteRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ingrediente no encontrado"));
        if ((!ing.getNombre().equalsIgnoreCase(dto.getNombre().trim()) || !ing.getPizza().getId().equals(dto.getPizzaId()))
                && ingredienteRepository.existsByNombreIgnoreCaseAndPizzaId(dto.getNombre().trim(), dto.getPizzaId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un ingrediente con ese nombre para esta pizza");
        }
        Pizza pizza = pizzaRepository.findById(dto.getPizzaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pizza no encontrada"));

        ing.setNombre(dto.getNombre().trim());
        if (dto.getEsExtra() != null) ing.setEsExtra(dto.getEsExtra());
        if (dto.getCostoAdicional() != null) ing.setCostoAdicional(dto.getCostoAdicional());
        if (dto.getDisponible() != null) ing.setDisponible(dto.getDisponible());
        Pizza pizzaAnterior = ing.getPizza();
        if (!pizzaAnterior.getId().equals(pizza.getId())) {
            pizzaAnterior.removeIngrediente(ing);
            pizza.addIngrediente(ing);
        }
        return toDTO(ingredienteRepository.save(ing));
    }

    @Transactional
    public void eliminar(Long id) {
        if (!ingredienteRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ingrediente no encontrado");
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
