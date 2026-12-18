package com.pizzeria.order.controller;

import com.pizzeria.order.dto.PedidoRequestDTO;
import com.pizzeria.order.dto.PedidoResponseDTO;
import com.pizzeria.order.service.PedidoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.Positive;

// API REST CRUD de pedidos y actualización de estado.
@RestController
@RequestMapping("/api/pedidos")
@RequiredArgsConstructor
@Validated
public class PedidoController {

    private final PedidoService pedidoService;

    @GetMapping
    public ResponseEntity<List<PedidoResponseDTO>> listar() {
        return ResponseEntity.ok(pedidoService.listarTodos());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PedidoResponseDTO> obtenerPorId(@PathVariable @Positive Long id,
                                                          @RequestHeader("X-User-Id") Long requesterId,
                                                          @RequestHeader("X-User-Role") String role) {
        return ResponseEntity.ok(pedidoService.obtenerPorId(id, requesterId, role));
    }

    @GetMapping("/usuario/{usuarioId}")
    public ResponseEntity<List<PedidoResponseDTO>> listarPorUsuario(@PathVariable @Positive Long usuarioId,
                                                                     @RequestHeader("X-User-Id") Long requesterId,
                                                                     @RequestHeader("X-User-Role") String role) {
        if (!"ADMIN".equals(role) && !usuarioId.equals(requesterId)) throw new org.springframework.security.access.AccessDeniedException("No puede consultar pedidos de otro usuario");
        return ResponseEntity.ok(pedidoService.listarPorUsuario(usuarioId));
    }

    @PostMapping
    public ResponseEntity<PedidoResponseDTO> crear(@Valid @RequestBody PedidoRequestDTO dto,
                                                    @RequestHeader("X-User-Id") Long requesterId,
                                                    @RequestHeader("X-User-Role") String role,
                                                    @RequestHeader("Authorization") String authorization) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pedidoService.crear(dto, requesterId, role, authorization));
    }

    @PutMapping("/{id}")
    public ResponseEntity<PedidoResponseDTO> actualizar(@PathVariable @Positive Long id,
                                                        @Valid @RequestBody PedidoRequestDTO dto,
                                                        @RequestHeader("X-User-Role") String role,
                                                        @RequestHeader("Authorization") String authorization) {
        requireAdmin(role);
        return ResponseEntity.ok(pedidoService.actualizar(id, dto, authorization));
    }

    @PatchMapping("/{id}/estado")
    public ResponseEntity<PedidoResponseDTO> cambiarEstado(@PathVariable @Positive Long id,
                                                           @RequestBody Map<String, String> body,
                                                           @RequestHeader("X-User-Role") String role) {
        requireAdmin(role);
        return ResponseEntity.ok(pedidoService.cambiarEstado(id, body.get("estado")));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable @Positive Long id,
                                         @RequestHeader("X-User-Role") String role) {
        requireAdmin(role);
        pedidoService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    private void requireAdmin(String role) {
        if (!"ADMIN".equals(role)) throw new org.springframework.security.access.AccessDeniedException("Se requiere rol ADMIN");
    }
}
