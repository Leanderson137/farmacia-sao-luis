package br.com.farmaciasaoluis.produtos.cadastro.dto;

import java.time.Instant;

/** Produto com a categoria e o resumo dos lotes (saldo, valor parado, próxima validade), como as telas recebem. */
public record ProdutoResponse(
    String id,
    String name,
    String activeIngredient,
    String concentration,
    String presentation,
    String manufacturer,
    String sku,
    String barcode,
    String categoryId,
    String categoryName,
    String unitOfMeasure,
    Double lastCost,
    Double salePrice,
    Double pmc,
    Integer minimumStock,
    Integer alertDaysBeforeExpiry,
    String anvisaRegistration,
    String drugType,
    String tarja,
    String controlList,
    Boolean requiresPrescription,
    Boolean retainsPrescription,
    String ncm,
    String cest,
    Integer taxOrigin,
    Boolean active,
    Instant createdAt,
    Instant updatedAt,
    Integer availableQuantity,
    Integer expiredQuantity,
    Double stockValue,
    Double averageCost,
    String nextExpiration,
    Integer lotCount) {
}
