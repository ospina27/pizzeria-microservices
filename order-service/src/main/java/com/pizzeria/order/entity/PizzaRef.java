package com.pizzeria.order.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

// Referencia de solo lectura a la tabla pizzas para la relación FK de pedidos.
@Entity
@Table(name = "pizzas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PizzaRef {

    @Id
    private Long id;

    private String nombre;
    private String tamano;
    private BigDecimal precio;
    private Boolean disponible;
}
