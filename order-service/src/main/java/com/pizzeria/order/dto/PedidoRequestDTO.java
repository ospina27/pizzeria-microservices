package com.pizzeria.order.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Datos de entrada para crear o actualizar un pedido.
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PedidoRequestDTO {

    @NotNull(message = "El usuarioId es obligatorio")
    @Positive
    private Long usuarioId;

    @NotNull(message = "El pizzaId es obligatorio")
    @Positive
    private Long pizzaId;

    @NotNull(message = "La cantidad es obligatoria")
    @Min(value = 1, message = "La cantidad mínima es 1")
    @jakarta.validation.constraints.Max(value = 99, message = "La cantidad máxima por pedido es 99")
    private Integer cantidad;

    private String estado;

    @NotBlank(message = "La dirección de entrega es obligatoria")
    @Size(max = 200)
    private String direccionEntrega;

    @Size(max = 250)
    private String notas;
}
