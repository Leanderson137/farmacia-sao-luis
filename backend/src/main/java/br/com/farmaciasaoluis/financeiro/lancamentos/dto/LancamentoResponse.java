package br.com.farmaciasaoluis.financeiro.lancamentos.dto;

import java.time.Instant;

/** Um lançamento do extrato. direction: in (entrada) ou out (saída). */
public record LancamentoResponse(
    String id,
    String accountId,
    String accountName,
    String direction,
    Double amount,
    Instant occurredAt,
    String chartAccountName,
    String chartAccountCode,
    String description,
    String payableId,
    String receivableId,
    String saleId,
    String transferGroup,
    String userName) {
}
