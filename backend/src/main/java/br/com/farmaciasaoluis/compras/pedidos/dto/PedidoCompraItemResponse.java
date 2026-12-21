package br.com.farmaciasaoluis.compras.pedidos.dto;

/** Um produto do pedido: quanto foi pedido, quanto já chegou e o custo. */
public record PedidoCompraItemResponse(
    String id,
    String productId,
    String productName,
    String barcode,
    Integer quantity,
    Integer receivedQuantity,
    Double unitCost,
    Double total) {
}
