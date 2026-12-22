package br.com.farmaciasaoluis.financeiro.lancamentos.dto;

import java.math.BigDecimal;
import java.time.Instant;

import org.jspecify.annotations.Nullable;

/** Um lançamento do extrato. direction: in (entrada) ou out (saída). */
public record LancamentoResponse(
    String id,
    String accountId,
    String accountName,
    String direction,
    BigDecimal amount,
    Instant occurredAt,
    @Nullable String chartAccountName,
    @Nullable String chartAccountCode,
    String description,
    @Nullable String payableId,
    @Nullable String receivableId,
    @Nullable String saleId,
    @Nullable String transferGroup,
    String userName) {
}
