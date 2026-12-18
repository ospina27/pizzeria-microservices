package com.pizzeria.menu.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;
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
    @Size(max = 100)
    private String nombre;

    @NotBlank(message = "La descripción es obligatoria")
    @Size(max = 300)
    private String descripcion;

    @NotBlank(message = "El tamaño es obligatorio (PERSONAL, MEDIANA, GRANDE, FAMILIAR)")
    @Pattern(regexp = "(?i)PERSONAL|MEDIANA|GRANDE|FAMILIAR", message = "Tamaño inválido")
    @Size(max = 30)
    private String tamano;

    @NotNull(message = "El precio es obligatorio")
    @DecimalMin(value = "0.01", message = "El precio debe ser mayor a 0")
    private BigDecimal precio;

    private Boolean disponible;
    @Size(max = 300)
    private String imagenUrl;
}
