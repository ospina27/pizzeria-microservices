package com.pizzeria.menu.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

// Datos de entrada para crear o editar una pizza.
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PizzaRequestDTO {

    @NotBlank(message = "El nombre de la pizza es obligatorio")
    private String nombre;

    @NotBlank(message = "La descripción es obligatoria")
    private String descripcion;

    @NotBlank(message = "El tamaño es obligatorio (PERSONAL, MEDIANA, GRANDE, FAMILIAR)")
    private String tamano;

    @NotNull(message = "El precio es obligatorio")
    @DecimalMin(value = "0.01", message = "El precio debe ser mayor a 0")
    private BigDecimal precio;

    private Boolean disponible;
    private String imagenUrl;
}
