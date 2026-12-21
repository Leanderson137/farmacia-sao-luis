package br.com.farmaciasaoluis.estoque.inventario.dto;

import java.time.Instant;

/** Inventário com o resumo da contagem. status: open, closed ou cancelled. */
public record InventarioResponse(
    String id,
    String countNumber,
    String description,
    String status,
    String categoryId,
    String categoryName,
    Instant startedAt,
    String startedByName,
    Instant closedAt,
    String closedByName,
    Integer itemCount,
    Integer countedCount,
    Double differenceValue) {
}
