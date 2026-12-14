package com.pizzeria.menu.service;

import com.pizzeria.menu.dto.IngredienteResponseDTO;
import com.pizzeria.menu.dto.PizzaRequestDTO;
import com.pizzeria.menu.dto.PizzaResponseDTO;
import com.pizzeria.menu.entity.Ingrediente;
import com.pizzeria.menu.entity.Pizza;
import com.pizzeria.menu.repository.PizzaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Lógica de negocio para el catálogo de pizzas.
@Service
@RequiredArgsConstructor
public class PizzaService {

    private final PizzaRepository pizzaRepository;

    @Transactional(readOnly = true)
    public List<PizzaResponseDTO> listarTodas() {
        return pizzaRepository.findAll().stream().map(this::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public PizzaResponseDTO obtenerPorId(Long id) {
        Pizza pizza = pizzaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Pizza no encontrada con id: " + id));
        return toDTO(pizza);
    }

    @Transactional
    public PizzaResponseDTO crear(PizzaRequestDTO dto) {
        if (pizzaRepository.existsByNombreIgnoreCase(dto.getNombre())) {
            throw new IllegalArgumentException("Ya existe una pizza con el nombre: " + dto.getNombre());
        }
        Pizza pizza = new Pizza();
        pizza.setNombre(dto.getNombre());
        pizza.setDescripcion(dto.getDescripcion());
        pizza.setTamano(dto.getTamano().toUpperCase());
        pizza.setPrecio(dto.getPrecio());
        pizza.setDisponible(dto.getDisponible() != null ? dto.getDisponible() : true);
        pizza.setImagenUrl(dto.getImagenUrl());
        return toDTO(pizzaRepository.save(pizza));
    }

    @Transactional
    public PizzaResponseDTO actualizar(Long id, PizzaRequestDTO dto) {
        Pizza pizza = pizzaRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Pizza no encontrada con id: " + id));

        if (!pizza.getNombre().equalsIgnoreCase(dto.getNombre()) &&
                pizzaRepository.existsByNombreIgnoreCase(dto.getNombre())) {
            throw new IllegalArgumentException("Ya existe otra pizza con el nombre: " + dto.getNombre());
        }

        pizza.setNombre(dto.getNombre());
        pizza.setDescripcion(dto.getDescripcion());
        pizza.setTamano(dto.getTamano().toUpperCase());
        pizza.setPrecio(dto.getPrecio());
        if (dto.getDisponible() != null) {
            pizza.setDisponible(dto.getDisponible());
        }
        pizza.setImagenUrl(dto.getImagenUrl());
        return toDTO(pizzaRepository.save(pizza));
    }

    @Transactional
    public void eliminar(Long id) {
        if (!pizzaRepository.existsById(id)) {
            throw new IllegalArgumentException("Pizza no encontrada con id: " + id);
        }
        pizzaRepository.deleteById(id);
    }

    private PizzaResponseDTO toDTO(Pizza p) {
        List<IngredienteResponseDTO> ingredientes = p.getIngredientes().stream()
                .map(this::toIngredienteDTO)
                .toList();
        return new PizzaResponseDTO(
                p.getId(), p.getNombre(), p.getDescripcion(), p.getTamano(),
                p.getPrecio(), p.getDisponible(), p.getImagenUrl(), ingredientes
        );
    }

    private IngredienteResponseDTO toIngredienteDTO(Ingrediente i) {
        return new IngredienteResponseDTO(
                i.getId(), i.getNombre(), i.getEsExtra(), i.getCostoAdicional(),
                i.getDisponible(), i.getPizza().getId(), i.getPizza().getNombre()
        );
    }
}
