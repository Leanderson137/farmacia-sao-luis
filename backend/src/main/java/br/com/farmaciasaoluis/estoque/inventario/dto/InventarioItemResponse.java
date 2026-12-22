package br.com.farmaciasaoluis.estoque.inventario.dto;

import java.math.BigDecimal;

import org.jspecify.annotations.Nullable;

/** Um lote do inventário: saldo na abertura, quantidade contada e a diferença. */
public record InventarioItemResponse(
    String id,
    String lotId,
    String productId,
    String productName,
    @Nullable String barcode,
    String lotNumber,
    String expirationDate,
    Integer systemQuantity,
    @Nullable Integer countedQuantity,
    BigDecimal unitCost,
    @Nullable Integer difference) {
}
