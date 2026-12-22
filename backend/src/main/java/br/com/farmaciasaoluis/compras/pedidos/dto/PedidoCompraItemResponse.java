package br.com.farmaciasaoluis.compras.pedidos.dto;

import java.math.BigDecimal;

import org.jspecify.annotations.Nullable;

/** Um produto do pedido: quanto foi pedido, quanto já chegou e o custo. */
public record PedidoCompraItemResponse(
    String id,
    String productId,
    String productName,
    @Nullable String barcode,
    Integer quantity,
    Integer receivedQuantity,
    BigDecimal unitCost,
    BigDecimal total) {
}
