package br.com.farmaciasaoluis.relatorios.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Curva ABC por faturamento no período: A até 80%, B até 95%, C o restante. */
public record CurvaAbcResponse(String start, String end, List<Item> items) {

    public record Item(
        String productId,
        String productName,
        String categoryName,
        Integer quantity,
        Double revenue,
        Double cost,
        Double grossProfit,
        Double marginPercent,
        Double sharePercent,
        Double cumulativePercent,
        @JsonProperty("class") String classe) {
    }
}
