package br.com.farmaciasaoluis.financeiro.contas.dto;

import java.math.BigDecimal;

import org.jspecify.annotations.Nullable;

/** Conta financeira com o saldo atual. kind: cash, bank ou acquirer. */
public record ContaFinanceiraResponse(
    String id,
    String name,
    String kind,
    Boolean active,
    @Nullable String systemKey,
    BigDecimal openingBalance,
    BigDecimal balance) {
}
