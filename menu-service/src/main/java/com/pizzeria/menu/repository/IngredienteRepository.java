package com.pizzeria.menu.repository;

import com.pizzeria.menu.entity.Ingrediente;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;

public interface IngredienteRepository extends JpaRepository<Ingrediente, Long> {
    @Override
    @EntityGraph(attributePaths = "pizza")
    List<Ingrediente> findAll();
    @EntityGraph(attributePaths = "pizza")
    List<Ingrediente> findByPizzaId(Long pizzaId);
    boolean existsByNombreIgnoreCaseAndPizzaId(String nombre, Long pizzaId);
}
