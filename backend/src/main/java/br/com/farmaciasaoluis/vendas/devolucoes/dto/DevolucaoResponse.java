package br.com.farmaciasaoluis.vendas.devolucoes.dto;

/** O estorno registrado: número, a situação da venda depois dele e o valor reembolsado. */
public record DevolucaoResponse(Long returnNumber, String saleStatus, Double refundAmount) {
}
