package com.pizzeria.user.controller;

import com.pizzeria.user.dto.LoginRequestDTO;
import com.pizzeria.user.dto.UsuarioRequestDTO;
import com.pizzeria.user.dto.UsuarioResponseDTO;
import com.pizzeria.user.service.UsuarioService;
import com.pizzeria.user.config.JwtService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import org.springframework.security.core.Authentication;

// API REST de usuarios y autenticación.
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final JwtService jwtService;

    @GetMapping("/usuarios")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UsuarioResponseDTO>> listar() {
        return ResponseEntity.ok(usuarioService.listarTodos());
    }

    @GetMapping("/usuarios/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN') or @usuarioService.esPropietario(#id, authentication.name)")
    public ResponseEntity<UsuarioResponseDTO> obtenerPorId(@PathVariable Long id) {
        return ResponseEntity.ok(usuarioService.obtenerPorId(id));
    }

    @PostMapping("/usuarios")
    public ResponseEntity<UsuarioResponseDTO> crear(@Valid @RequestBody UsuarioRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(usuarioService.crear(dto));
    }

    @PutMapping("/usuarios/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN') or @usuarioService.esPropietario(#id, authentication.name)")
    public ResponseEntity<UsuarioResponseDTO> actualizar(@PathVariable Long id,
                                                         @Valid @RequestBody UsuarioRequestDTO dto,
                                                         Authentication authentication) {
        return ResponseEntity.ok(usuarioService.actualizar(id, dto,
                authentication.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))));
    }

    @DeleteMapping("/usuarios/{id}")
    @org.springframework.security.access.prepost.PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        usuarioService.eliminar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/auth/login")
    public ResponseEntity<Map<String, Object>> login(@Valid @RequestBody LoginRequestDTO request) {
        UsuarioResponseDTO usuario = usuarioService.login(request);
        return ResponseEntity.ok(Map.of("mensaje", "Autenticación exitosa", "usuario", usuario,
                "token", jwtService.generar(usuario.getId(), usuario.getEmail(), usuario.getRol())));
    }
}
