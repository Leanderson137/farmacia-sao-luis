package br.com.farmaciasaoluis.financeiro.contasreceber.dto;

import java.time.Instant;

/** Conta a receber. amount = grossAmount − feeAmount. status: open, partial, received ou cancelled. */
public record ContaReceberResponse(
    String id,
    String description,
    String customerId,
    String customerName,
    String chartAccountId,
    String chartAccountName,
    String method,
    String competenceDate,
    String dueDate,
    Double grossAmount,
    Double feeAmount,
    Double amount,
    Double receivedAmount,
    Double openAmount,
    Boolean overdue,
    String status,
    String saleId,
    String saleNumber,
    String notes,
    Instant createdAt) {
}
