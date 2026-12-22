package br.com.farmaciasaoluis.financeiro.contasreceber.dto;

import java.math.BigDecimal;

/** A conta depois do recebimento: o total já recebido. */
public record ContaRecebidaResponse(String id, BigDecimal receivedAmount) {
}
