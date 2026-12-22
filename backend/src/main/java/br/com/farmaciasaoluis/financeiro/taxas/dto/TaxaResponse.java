package br.com.farmaciasaoluis.financeiro.taxas.dto;

import java.math.BigDecimal;

/** Taxa (%) e prazo de recebimento (dias) de uma forma de pagamento. */
public record TaxaResponse(String method, BigDecimal feePercent, Integer settlementDays) {
}
