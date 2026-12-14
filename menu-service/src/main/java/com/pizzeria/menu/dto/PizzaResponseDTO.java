package com.pizzeria.menu.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

// Respuesta de pizza incluyendo sus ingredientes relacionados.
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PizzaResponseDTO {

    private Long id;
    private String nombre;
    private String descripcion;
    private String tamano;
    private BigDecimal precio;
    private Boolean disponible;
    private String imagenUrl;
    private List<IngredienteResponseDTO> ingredientes;
}
