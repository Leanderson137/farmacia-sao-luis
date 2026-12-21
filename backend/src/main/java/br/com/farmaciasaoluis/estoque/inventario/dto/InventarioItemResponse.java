package br.com.farmaciasaoluis.estoque.inventario.dto;

/** Um lote do inventário: saldo na abertura, quantidade contada e a diferença. */
public record InventarioItemResponse(
    String id,
    String lotId,
    String productId,
    String productName,
    String barcode,
    String lotNumber,
    String expirationDate,
    Integer systemQuantity,
    Integer countedQuantity,
    Double unitCost,
    Integer difference) {
}
