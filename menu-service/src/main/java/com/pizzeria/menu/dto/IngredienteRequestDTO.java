package com.pizzeria.menu.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

// Datos de entrada para registrar o editar un ingrediente.
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class IngredienteRequestDTO {

    @NotBlank(message = "El nombre del ingrediente es obligatorio")
    private String nombre;

    private Boolean esExtra;

    @DecimalMin(value = "0.00", message = "El costo adicional no puede ser negativo")
    private BigDecimal costoAdicional;

    private Boolean disponible;

    @NotNull(message = "Debe especificar el ID de la pizza (pizzaId)")
    private Long pizzaId;
}
