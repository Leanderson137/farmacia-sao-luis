package br.com.farmaciasaoluis.compras.pedidos.dto;

import java.time.Instant;

/** Pedido de compra. status: draft, sent, partial, received ou cancelled. */
public record PedidoCompraResponse(
    String id,
    String orderNumber,
    String supplierId,
    String supplierName,
    String status,
    String expectedDate,
    String notes,
    Double total,
    Instant createdAt,
    String createdByName,
    Integer itemCount) {
}
