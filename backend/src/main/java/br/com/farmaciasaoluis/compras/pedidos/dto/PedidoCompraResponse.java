package br.com.farmaciasaoluis.compras.pedidos.dto;

import java.math.BigDecimal;
import java.time.Instant;

import org.jspecify.annotations.Nullable;

/** Pedido de compra. status: draft, sent, partial, received ou cancelled. */
public record PedidoCompraResponse(
    String id,
    String orderNumber,
    String supplierId,
    String supplierName,
    String status,
    @Nullable String expectedDate,
    @Nullable String notes,
    BigDecimal total,
    Instant createdAt,
    String createdByName,
    Integer itemCount) {
}
