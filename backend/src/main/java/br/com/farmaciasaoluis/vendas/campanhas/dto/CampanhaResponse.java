package br.com.farmaciasaoluis.vendas.campanhas.dto;

import java.time.Instant;

/** Campanha de desconto, para um produto ou uma categoria. */
public record CampanhaResponse(
    String id,
    String name,
    Double discountPercent,
    String productId,
    String productName,
    String categoryId,
    String categoryName,
    Instant startsAt,
    Instant endsAt,
    Boolean active,
    Instant createdAt,
    Instant updatedAt) {
}
