package com.pizzeria.menu.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

// Respuesta de ingrediente con referencia a su pizza padre.
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class IngredienteResponseDTO {

    private Long id;
    private String nombre;
    private Boolean esExtra;
    private BigDecimal costoAdicional;
    private Boolean disponible;
    private Long pizzaId;
    private String pizzaNombre;
}
