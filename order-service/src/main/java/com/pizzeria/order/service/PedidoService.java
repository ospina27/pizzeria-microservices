package com.pizzeria.order.service;

import com.pizzeria.order.client.ExternalServiceClient;
import com.pizzeria.order.dto.PedidoRequestDTO;
import com.pizzeria.order.dto.PedidoResponseDTO;
import com.pizzeria.order.entity.Pedido;
import com.pizzeria.order.entity.PizzaRef;
import com.pizzeria.order.entity.UsuarioRef;
import com.pizzeria.order.repository.PedidoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

// Lógica de negocio para pedidos y transiciones de estado.
@Service
@RequiredArgsConstructor
public class PedidoService {

    private static final Set<String> ESTADOS_VALIDOS = Set.of(
            "PENDIENTE", "EN_HORNO", "EN_CAMINO", "ENTREGADO", "CANCELADO"
    );

    private final PedidoRepository pedidoRepository;
    private final ExternalServiceClient externalServiceClient;

    @Transactional(readOnly = true)
    public List<PedidoResponseDTO> listarTodos() {
        return pedidoRepository.findAllByOrderByFechaPedidoDesc().stream().map(this::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public List<PedidoResponseDTO> listarPorUsuario(Long usuarioId) {
        return pedidoRepository.findByUsuarioIdOrderByFechaPedidoDesc(usuarioId).stream().map(this::toDTO).toList();
    }

    @Transactional(readOnly = true)
    public PedidoResponseDTO obtenerPorId(Long id) {
        Pedido pedido = pedidoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Pedido no encontrado con id: " + id));
        return toDTO(pedido);
    }

    // Crea un pedido validando cliente y pizza y calculando el total automáticamente.
    @Transactional
    public PedidoResponseDTO crear(PedidoRequestDTO dto) {
        UsuarioRef usuario = externalServiceClient.validarYObtenerUsuario(dto.getUsuarioId());
        PizzaRef pizza = externalServiceClient.validarYObtenerPizza(dto.getPizzaId());

        Pedido pedido = new Pedido();
        pedido.setUsuario(usuario);
        pedido.setPizza(pizza);
        pedido.setCantidad(dto.getCantidad());
        pedido.setTotal(pizza.getPrecio().multiply(BigDecimal.valueOf(dto.getCantidad())));
        pedido.setEstado("PENDIENTE");
        pedido.setDireccionEntrega(dto.getDireccionEntrega());
        pedido.setNotas(dto.getNotas());
        pedido.setFechaPedido(LocalDateTime.now());
        return toDTO(pedidoRepository.save(pedido));
    }

    @Transactional
    public PedidoResponseDTO actualizar(Long id, PedidoRequestDTO dto) {
        Pedido pedido = pedidoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Pedido no encontrado con id: " + id));

        UsuarioRef usuario = externalServiceClient.validarYObtenerUsuario(dto.getUsuarioId());
        PizzaRef pizza = externalServiceClient.validarYObtenerPizza(dto.getPizzaId());

        pedido.setUsuario(usuario);
        pedido.setPizza(pizza);
        pedido.setCantidad(dto.getCantidad());
        pedido.setTotal(pizza.getPrecio().multiply(BigDecimal.valueOf(dto.getCantidad())));
        pedido.setDireccionEntrega(dto.getDireccionEntrega());
        pedido.setNotas(dto.getNotas());
        return toDTO(pedidoRepository.save(pedido));
    }

    @Transactional
    public PedidoResponseDTO cambiarEstado(Long id, String nuevoEstado) {
        Pedido pedido = pedidoRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Pedido no encontrado con id: " + id));
        String estado = normalizarEstado(nuevoEstado);
        Set<String> siguientes = switch (pedido.getEstado()) {
            case "PENDIENTE" -> Set.of("EN_HORNO", "CANCELADO");
            case "EN_HORNO" -> Set.of("EN_CAMINO", "CANCELADO");
            case "EN_CAMINO" -> Set.of("ENTREGADO");
            default -> Set.of();
        };
        if (!siguientes.contains(estado)) throw new IllegalArgumentException("Transición de estado no permitida: " + pedido.getEstado() + " → " + estado);
        pedido.setEstado(estado);
        return toDTO(pedidoRepository.save(pedido));
    }

    @Transactional
    public void eliminar(Long id) {
        if (!pedidoRepository.existsById(id)) {
            throw new IllegalArgumentException("Pedido no encontrado con id: " + id);
        }
        pedidoRepository.deleteById(id);
    }

    private String normalizarEstado(String estado) {
        if (estado == null || estado.isBlank()) return "PENDIENTE";
        String upper = estado.trim().toUpperCase();
        if (!ESTADOS_VALIDOS.contains(upper)) {
            throw new IllegalArgumentException("Estado inválido. Valores permitidos: " + ESTADOS_VALIDOS);
        }
        return upper;
    }

    private PedidoResponseDTO toDTO(Pedido p) {
        return new PedidoResponseDTO(
                p.getId(), p.getUsuario().getId(), p.getUsuario().getNombre(),
                p.getPizza().getId(), p.getPizza().getNombre(), p.getPizza().getTamano(),
                p.getCantidad(), p.getTotal(), p.getEstado(),
                p.getDireccionEntrega(), p.getNotas(), p.getFechaPedido()
        );
    }
}
