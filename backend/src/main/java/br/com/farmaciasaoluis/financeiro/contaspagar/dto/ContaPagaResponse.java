package br.com.farmaciasaoluis.financeiro.contaspagar.dto;

/** A conta depois do pagamento: o total já pago. */
public record ContaPagaResponse(String id, Double paidAmount) {
}
