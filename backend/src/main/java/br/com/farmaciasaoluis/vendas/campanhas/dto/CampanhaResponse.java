package br.com.farmaciasaoluis.vendas.campanhas.dto;

import java.math.BigDecimal;
import java.time.Instant;

import org.jspecify.annotations.Nullable;

/** Campanha de desconto, para um produto ou uma categoria. */
public record CampanhaResponse(
    String id,
    String name,
    BigDecimal discountPercent,
    @Nullable String productId,
    @Nullable String productName,
    @Nullable String categoryId,
    @Nullable String categoryName,
    Instant startsAt,
    Instant endsAt,
    Boolean active,
    Instant createdAt,
    Instant updatedAt) {
}
