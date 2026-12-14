package com.pizzeria.order.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Referencia de solo lectura a la tabla usuarios para la relación FK de pedidos.
@Entity
@Table(name = "usuarios")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UsuarioRef {

    @Id
    private Long id;

    private String nombre;
    private String email;
    private String direccion;
}
