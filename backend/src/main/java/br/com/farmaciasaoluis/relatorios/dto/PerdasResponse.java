package br.com.farmaciasaoluis.relatorios.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.jspecify.annotations.Nullable;

/** Perdas de estoque no período, uma a uma e somadas por motivo. */
public record PerdasResponse(String start, String end, List<Item> items, List<Motivo> byReason) {

    public record Item(Instant movedAt, String productName, String lotNumber, Integer quantity, BigDecimal value, @Nullable String lossReason,
                       @Nullable String reason, String userName) {
    }

    public record Motivo(@Nullable String lossReason, Integer quantity, BigDecimal value) {
    }
}
