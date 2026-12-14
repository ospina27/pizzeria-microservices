package com.pizzeria.menu.controller;

import com.pizzeria.menu.dto.IngredienteRequestDTO;
import com.pizzeria.menu.dto.IngredienteResponseDTO;
import com.pizzeria.menu.service.IngredienteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

// API REST CRUD de ingredientes.
@RestController
@RequestMapping("/api/ingredientes")
@RequiredArgsConstructor
public class IngredienteController {

    private final IngredienteService ingredienteService;

    @GetMapping
    public ResponseEntity<List<IngredienteResponseDTO>> listar() {
        return ResponseEntity.ok(ingredienteService.listarTodos());
    }

    @GetMapping("/pizza/{pizzaId}")
    public ResponseEntity<List<IngredienteResponseDTO>> listarPorPizza(@PathVariable Long pizzaId) {
        return ResponseEntity.ok(ingredienteService.listarPorPizza(pizzaId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<IngredienteResponseDTO> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(ingredienteService.obtenerPorId(id));
    }

    @PostMapping
    public ResponseEntity<IngredienteResponseDTO> crear(@Valid @RequestBody IngredienteRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ingredienteService.crear(dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<IngredienteResponseDTO> actualizar(@PathVariable Long id,
                                                             @Valid @RequestBody IngredienteRequestDTO dto) {
        return ResponseEntity.ok(ingredienteService.actualizar(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        ingredienteService.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
