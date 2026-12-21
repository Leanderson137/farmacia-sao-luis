package br.com.farmaciasaoluis.financeiro.taxas.dto;

/** Taxa (%) e prazo de recebimento (dias) de uma forma de pagamento. */
public record TaxaResponse(String method, Double feePercent, Integer settlementDays) {
}
