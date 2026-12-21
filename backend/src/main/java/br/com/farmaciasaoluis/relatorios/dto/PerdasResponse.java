package br.com.farmaciasaoluis.relatorios.dto;

import java.time.Instant;
import java.util.List;

/** Perdas de estoque no período, uma a uma e somadas por motivo. */
public record PerdasResponse(String start, String end, List<Item> items, List<Motivo> byReason) {

    public record Item(Instant movedAt, String productName, String lotNumber, Integer quantity, Double value, String lossReason,
                       String reason, String userName) {
    }

    public record Motivo(String lossReason, Double quantity, Double value) {
    }
}
