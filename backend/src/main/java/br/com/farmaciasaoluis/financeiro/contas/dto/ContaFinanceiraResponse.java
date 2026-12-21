package br.com.farmaciasaoluis.financeiro.contas.dto;

/** Conta financeira com o saldo atual. kind: cash, bank ou acquirer. */
public record ContaFinanceiraResponse(
    String id,
    String name,
    String kind,
    Boolean active,
    String systemKey,
    Double openingBalance,
    Double balance) {
}
