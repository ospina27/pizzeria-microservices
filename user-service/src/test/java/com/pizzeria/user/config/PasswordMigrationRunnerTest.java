package com.pizzeria.user.config;

import com.pizzeria.user.entity.Usuario;
import com.pizzeria.user.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PasswordMigrationRunnerTest {

    @Test
    void migratesPlaintextOnceAndPreservesExistingHashesAndNulls() {
        UsuarioRepository repository = mock(UsuarioRepository.class);
        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        Usuario plaintext = usuario("plain-secret");
        Usuario alreadyHashed = usuario(encoder.encode("existing-secret"));
        Usuario missingPassword = usuario(null);
        when(repository.findAll()).thenReturn(List.of(plaintext, alreadyHashed, missingPassword));
        PasswordMigrationRunner runner = new PasswordMigrationRunner(repository, encoder);

        runner.run(new DefaultApplicationArguments(new String[0]));
        String migratedHash = plaintext.getPassword();
        runner.run(new DefaultApplicationArguments(new String[0]));

        assertTrue(encoder.matches("plain-secret", migratedHash));
        assertTrue(migratedHash.startsWith("$2"));
        assertEquals(migratedHash, plaintext.getPassword(), "second startup must not rehash the value");
        assertTrue(encoder.matches("existing-secret", alreadyHashed.getPassword()));
        assertFalse(plaintext.getPassword().contains("plain-secret"));
        assertNull(missingPassword.getPassword());
    }

    private Usuario usuario(String password) {
        Usuario usuario = new Usuario();
        usuario.setPassword(password);
        return usuario;
    }
}
