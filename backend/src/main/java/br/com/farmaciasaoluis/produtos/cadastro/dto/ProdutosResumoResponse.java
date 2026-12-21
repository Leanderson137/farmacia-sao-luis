package br.com.farmaciasaoluis.produtos.cadastro.dto;

/** Totais da lista filtrada: quantos produtos, unidades válidas e valor a custo. */
public record ProdutosResumoResponse(Integer count, Integer units, Double value) {
}
