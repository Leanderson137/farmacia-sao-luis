package br.com.farmaciasaoluis.relatorios.dto;

import java.util.List;

/** Giro e cobertura: unidades vendidas, estoque, giro (custo vendido ÷ valor em estoque) e dias de cobertura. */
public record GiroResponse(String start, String end, Integer totalItems, Integer staleCount, Double staleValue, List<Item> items) {

    public record Item(
        String productId,
        String productName,
        String categoryName,
        Integer soldQuantity,
        Integer stockQuantity,
        Double stockValue,
        Double turnover,
        Integer coverageDays) {
    }
}
