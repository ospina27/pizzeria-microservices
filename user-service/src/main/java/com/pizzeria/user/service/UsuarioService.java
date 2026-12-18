package com.pizzeria.user.service;

import com.pizzeria.user.dto.LoginRequestDTO;
import com.pizzeria.user.dto.UsuarioRequestDTO;
import com.pizzeria.user.dto.UsuarioResponseDTO;
import com.pizzeria.user.entity.Usuario;
import com.pizzeria.user.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

// Lógica de negocio para gestión de usuarios y autenticación.
@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public boolean esPropietario(Long id, String email) {
        return usuarioRepository.findById(id).map(u -> u.getEmail().equalsIgnoreCase(email)).orElse(false);
    }

    public List<UsuarioResponseDTO> listarTodos() {
        return usuarioRepository.findAll().stream().map(this::toDTO).toList();
    }

    public UsuarioResponseDTO obtenerPorId(Long id) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
        return toDTO(usuario);
    }

    // Registra un usuario nuevo validando que el correo sea único.
    @Transactional
    public UsuarioResponseDTO crear(UsuarioRequestDTO dto) {
        return crear(dto, false);
    }

    @Transactional
    public UsuarioResponseDTO crear(UsuarioRequestDTO dto, boolean administrador) {
        dto.setEmail(dto.getEmail().trim().toLowerCase());
        if (usuarioRepository.existsByEmailIgnoreCase(dto.getEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe un usuario registrado con ese email");
        }
        if (dto.getPassword() == null || dto.getPassword().isBlank()) {
            throw new IllegalArgumentException("La contraseña es obligatoria");
        }
        Usuario usuario = new Usuario();
        usuario.setNombre(dto.getNombre());
        usuario.setEmail(dto.getEmail());
        usuario.setTelefono(dto.getTelefono());
        usuario.setDireccion(dto.getDireccion());
        usuario.setPassword(passwordEncoder.encode(dto.getPassword()));
        String rol = administrador && dto.getRol() != null && !dto.getRol().isBlank()
                ? dto.getRol().trim().toUpperCase() : "CLIENTE";
        if (!rol.equals("ADMIN") && !rol.equals("CLIENTE")) {
            throw new IllegalArgumentException("Rol inválido");
        }
        usuario.setRol(rol);
        usuario.setActivo(administrador && dto.getActivo() != null ? dto.getActivo() : true);
        usuario.setFechaRegistro(LocalDateTime.now());
        return toDTO(usuarioRepository.save(usuario));
    }

    @Transactional
    public UsuarioResponseDTO actualizar(Long id, UsuarioRequestDTO dto) {
        return actualizar(id, dto, false);
    }

    @Transactional
    public UsuarioResponseDTO actualizar(Long id, UsuarioRequestDTO dto, boolean administrador) {
        Usuario usuario = usuarioRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));

        dto.setEmail(dto.getEmail().trim().toLowerCase());
        if (!usuario.getEmail().equalsIgnoreCase(dto.getEmail()) && usuarioRepository.existsByEmailIgnoreCase(dto.getEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El email ya está en uso por otro usuario");
        }

        usuario.setNombre(dto.getNombre());
        usuario.setEmail(dto.getEmail());
        usuario.setTelefono(dto.getTelefono());
        usuario.setDireccion(dto.getDireccion());
        if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
            usuario.setPassword(passwordEncoder.encode(dto.getPassword()));
        }
        if (administrador) {
            if (dto.getRol() != null && !dto.getRol().isBlank()) {
                String rol = dto.getRol().trim().toUpperCase();
                if (!rol.equals("ADMIN") && !rol.equals("CLIENTE")) throw new IllegalArgumentException("Rol inválido");
                usuario.setRol(rol);
            }
            if (dto.getActivo() != null) usuario.setActivo(dto.getActivo());
        }
        return toDTO(usuarioRepository.save(usuario));
    }

    @Transactional
    public void eliminar(Long id) {
        if (!usuarioRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Usuario no encontrado");
        }
        usuarioRepository.deleteById(id);
    }

    // Valida credenciales y estado activo para inicio de sesión.
    public UsuarioResponseDTO login(LoginRequestDTO request) {
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(request.getEmail().trim())
                .orElseThrow(() -> new IllegalArgumentException("Credenciales inválidas"));
        if (!passwordEncoder.matches(request.getPassword(), usuario.getPassword())) {
            throw new IllegalArgumentException("Credenciales inválidas");
        }
        if (Boolean.FALSE.equals(usuario.getActivo())) {
            throw new IllegalArgumentException("El usuario se encuentra inactivo");
        }
        return toDTO(usuario);
    }

    private UsuarioResponseDTO toDTO(Usuario u) {
        return new UsuarioResponseDTO(
                u.getId(), u.getNombre(), u.getEmail(), u.getTelefono(),
                u.getDireccion(), u.getRol(), u.getActivo(), u.getFechaRegistro()
        );
    }
}
