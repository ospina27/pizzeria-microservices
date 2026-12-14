package com.pizzeria.order.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

// Respuesta de pedido con los nombres resueltos de cliente y pizza.
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PedidoResponseDTO {

    private Long id;
    private Long usuarioId;
    private String usuarioNombre;
    private Long pizzaId;
    private String pizzaNombre;
    private String pizzaTamano;
    private Integer cantidad;
    private BigDecimal total;
    private String estado;
    private String direccionEntrega;
    private String notas;
    private LocalDateTime fechaPedido;
}
