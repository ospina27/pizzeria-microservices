package com.pizzeria.menu.repository;

import com.pizzeria.menu.entity.Ingrediente;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface IngredienteRepository extends JpaRepository<Ingrediente, Long> {
    List<Ingrediente> findByPizzaId(Long pizzaId);
}
