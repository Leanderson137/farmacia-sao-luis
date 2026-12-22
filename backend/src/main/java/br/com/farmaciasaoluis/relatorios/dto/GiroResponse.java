package br.com.farmaciasaoluis.relatorios.dto;

import java.math.BigDecimal;
import java.util.List;

import org.jspecify.annotations.Nullable;

/** Giro e cobertura: unidades vendidas, estoque, giro (custo vendido ÷ valor em estoque) e dias de cobertura. */
public record GiroResponse(String start, String end, Integer totalItems, Integer staleCount, BigDecimal staleValue, List<Item> items) {

    public record Item(
        String productId,
        String productName,
        String categoryName,
        Integer soldQuantity,
        Integer stockQuantity,
        BigDecimal stockValue,
        @Nullable BigDecimal turnover,
        @Nullable Integer coverageDays) {
    }
}
