package com.pizzeria.order.repository;

import com.pizzeria.order.entity.PizzaRef;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PizzaRefRepository extends JpaRepository<PizzaRef, Long> {
}
