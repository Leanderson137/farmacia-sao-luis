package br.com.farmaciasaoluis.estoque.inventario.dto;

import java.math.BigDecimal;
import java.time.Instant;

import org.jspecify.annotations.Nullable;

/** Inventário com o resumo da contagem. status: open, closed ou cancelled. */
public record InventarioResponse(
    String id,
    String countNumber,
    String description,
    String status,
    @Nullable String categoryId,
    @Nullable String categoryName,
    Instant startedAt,
    String startedByName,
    @Nullable Instant closedAt,
    @Nullable String closedByName,
    Integer itemCount,
    Integer countedCount,
    @Nullable BigDecimal differenceValue) {
}
