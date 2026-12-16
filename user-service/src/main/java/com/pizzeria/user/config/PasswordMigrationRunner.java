package com.pizzeria.user.config;

import com.pizzeria.user.repository.UsuarioRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class PasswordMigrationRunner implements ApplicationRunner {
    private final UsuarioRepository repository;
    private final PasswordEncoder encoder;
    public PasswordMigrationRunner(UsuarioRepository repository, PasswordEncoder encoder) {
        this.repository = repository; this.encoder = encoder;
    }
    @Override @Transactional public void run(ApplicationArguments args) {
        repository.findAll().stream().filter(u -> u.getPassword() != null)
                .filter(u -> !u.getPassword().startsWith("$2a$") && !u.getPassword().startsWith("$2b$") && !u.getPassword().startsWith("$2y$"))
                .forEach(u -> u.setPassword(encoder.encode(u.getPassword())));
    }
}
