package com.pizzeria.menu.repository;

import com.pizzeria.menu.entity.Pizza;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PizzaRepository extends JpaRepository<Pizza, Long> {
    boolean existsByNombreIgnoreCase(String nombre);
    List<Pizza> findByDisponibleTrue();
}
