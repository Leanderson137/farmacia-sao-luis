package br.com.farmaciasaoluis.relatorios.dto;

import java.util.List;

/** Valor do estoque válido por categoria, a custo e a preço de venda, e o total. */
public record ValorDoEstoqueResponse(List<Categoria> categories, Total total) {

    public record Categoria(String categoryName, Integer products, Integer units, Double costValue, Double saleValue, Double expiredValue) {
    }

    public record Total(Long units, Double costValue, Double saleValue, Double expiredValue) {
    }
}
