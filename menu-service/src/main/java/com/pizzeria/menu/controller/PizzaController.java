package com.pizzeria.menu.controller;

import com.pizzeria.menu.dto.PizzaRequestDTO;
import com.pizzeria.menu.dto.PizzaResponseDTO;
import com.pizzeria.menu.service.PizzaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.Positive;

// API REST CRUD de pizzas.
@RestController
@RequestMapping("/api/pizzas")
@RequiredArgsConstructor
@Validated
public class PizzaController {

    private final PizzaService pizzaService;

    @GetMapping
    public ResponseEntity<List<PizzaResponseDTO>> listar() {
        return ResponseEntity.ok(pizzaService.listarDisponibles());
    }

    @GetMapping("/admin")
    public ResponseEntity<List<PizzaResponseDTO>> listarAdministracion() {
        return ResponseEntity.ok(pizzaService.listarTodas());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PizzaResponseDTO> obtenerPorId(@PathVariable @Positive Long id) {
        return ResponseEntity.ok(pizzaService.obtenerPorId(id));
    }

    @PostMapping
    public ResponseEntity<PizzaResponseDTO> crear(@Valid @RequestBody PizzaRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pizzaService.crear(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PizzaResponseDTO> actualizar(@PathVariable @Positive Long id,
                                                       @Valid @RequestBody PizzaRequestDTO dto) {
        return ResponseEntity.ok(pizzaService.actualizar(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable @Positive Long id) {
        pizzaService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
