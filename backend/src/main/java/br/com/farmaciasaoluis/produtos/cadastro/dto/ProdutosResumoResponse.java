package br.com.farmaciasaoluis.produtos.cadastro.dto;

import java.math.BigDecimal;

/** Totais da lista filtrada: quantos produtos, unidades válidas e valor a custo. */
public record ProdutosResumoResponse(Integer count, Integer units, BigDecimal value) {
}
