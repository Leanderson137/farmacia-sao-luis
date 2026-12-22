package br.com.farmaciasaoluis.produtos.cadastro.dto;

import java.math.BigDecimal;

/** Quantos produtos ativos há em cada situação (filtros da tela de estoque) e os totais em estoque. */
public record ProdutosSituacoesResponse(
    Integer all,
    Integer low,
    Integer expiring,
    Integer expired,
    Integer out,
    Integer controlled,
    Integer inactive,
    Integer units,
    BigDecimal value,
    BigDecimal saleValue) {
}
