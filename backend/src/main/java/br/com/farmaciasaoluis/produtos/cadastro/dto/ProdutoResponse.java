package br.com.farmaciasaoluis.produtos.cadastro.dto;

import java.math.BigDecimal;
import java.time.Instant;

import org.jspecify.annotations.Nullable;

/** Produto com a categoria e o resumo dos lotes (saldo, valor parado, próxima validade), como as telas recebem. */
public record ProdutoResponse(
    String id,
    String name,
    @Nullable String activeIngredient,
    @Nullable String concentration,
    @Nullable String presentation,
    @Nullable String manufacturer,
    String sku,
    @Nullable String barcode,
    String categoryId,
    String categoryName,
    String unitOfMeasure,
    BigDecimal lastCost,
    BigDecimal salePrice,
    @Nullable BigDecimal pmc,
    Integer minimumStock,
    Integer alertDaysBeforeExpiry,
    @Nullable String anvisaRegistration,
    @Nullable String drugType,
    @Nullable String tarja,
    @Nullable String controlList,
    Boolean requiresPrescription,
    Boolean retainsPrescription,
    @Nullable String ncm,
    @Nullable String cest,
    @Nullable Integer taxOrigin,
    Boolean active,
    Instant createdAt,
    Instant updatedAt,
    Integer availableQuantity,
    Integer expiredQuantity,
    BigDecimal stockValue,
    @Nullable BigDecimal averageCost,
    @Nullable String nextExpiration,
    Integer lotCount) {
}
