package com.pizzeria.user.service;

import com.pizzeria.user.dto.UsuarioRequestDTO;
import com.pizzeria.user.entity.Usuario;
import com.pizzeria.user.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock UsuarioRepository repository;
    @Mock PasswordEncoder passwordEncoder;
    @InjectMocks UsuarioService service;

    @Test
    void publicRegistrationAlwaysCreatesActiveClientAndStoresHash() {
        when(repository.existsByEmailIgnoreCase("new@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Secret123")).thenReturn("$2a$hash");
        when(repository.save(any(Usuario.class))).thenAnswer(invocation -> invocation.getArgument(0));
        UsuarioRequestDTO dto = new UsuarioRequestDTO("New User", " New@Example.com ", "3105550100",
                "Calle 1", "Secret123", "ADMIN", false);

        service.crear(dto, false);

        ArgumentCaptor<Usuario> saved = ArgumentCaptor.forClass(Usuario.class);
        verify(repository).save(saved.capture());
        assertEquals("new@example.com", saved.getValue().getEmail());
        assertEquals("$2a$hash", saved.getValue().getPassword());
        assertEquals("CLIENTE", saved.getValue().getRol());
        assertEquals(true, saved.getValue().getActivo());
    }

    @Test
    void administratorMayAssignAdminRole() {
        when(repository.existsByEmailIgnoreCase("admin2@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Secret123")).thenReturn("$2a$hash");
        when(repository.save(any(Usuario.class))).thenAnswer(invocation -> invocation.getArgument(0));
        UsuarioRequestDTO dto = new UsuarioRequestDTO("Admin", "admin2@example.com", "3105550100",
                "Calle 1", "Secret123", "ADMIN", true);

        service.crear(dto, true);

        ArgumentCaptor<Usuario> saved = ArgumentCaptor.forClass(Usuario.class);
        verify(repository).save(saved.capture());
        assertEquals("ADMIN", saved.getValue().getRol());
    }

    @Test
    void duplicateEmailIsRejectedBeforePersistence() {
        when(repository.existsByEmailIgnoreCase("existing@example.com")).thenReturn(true);
        UsuarioRequestDTO dto = new UsuarioRequestDTO("Existing", "existing@example.com", "3105550100",
                "Calle 1", "Secret123", "CLIENTE", true);

        org.junit.jupiter.api.Assertions.assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> service.crear(dto, false));

        verify(repository, never()).save(any());
        verify(passwordEncoder, never()).encode(any());
    }
}
