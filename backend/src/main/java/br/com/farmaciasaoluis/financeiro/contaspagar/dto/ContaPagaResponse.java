package br.com.farmaciasaoluis.financeiro.contaspagar.dto;

import java.math.BigDecimal;

/** A conta depois do pagamento: o total já pago. */
public record ContaPagaResponse(String id, BigDecimal paidAmount) {
}
