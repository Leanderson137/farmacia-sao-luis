package br.com.farmaciasaoluis.vendas.devolucoes.dto;

import java.math.BigDecimal;

/** O estorno registrado: número, a situação da venda depois dele e o valor reembolsado. */
public record DevolucaoResponse(Long returnNumber, String saleStatus, BigDecimal refundAmount) {
}
