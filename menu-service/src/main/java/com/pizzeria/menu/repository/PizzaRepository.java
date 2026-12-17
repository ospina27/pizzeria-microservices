package com.pizzeria.menu.repository;

import com.pizzeria.menu.entity.Pizza;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;

public interface PizzaRepository extends JpaRepository<Pizza, Long> {
    boolean existsByNombreIgnoreCase(String nombre);
    @EntityGraph(attributePaths = "ingredientes")
    @Query("select distinct p from Pizza p where p.disponible = true")
    List<Pizza> findAvailableWithIngredients();
    @EntityGraph(attributePaths = "ingredientes")
    @Query("select distinct p from Pizza p")
    List<Pizza> findAllWithIngredientes();
}
