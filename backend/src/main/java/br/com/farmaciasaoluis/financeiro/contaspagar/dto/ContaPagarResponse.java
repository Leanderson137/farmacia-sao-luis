package br.com.farmaciasaoluis.financeiro.contaspagar.dto;

import java.time.Instant;

/** Conta a pagar. status: open, partial, paid ou cancelled; overdue = pendente e já vencida. */
public record ContaPagarResponse(
    String id,
    String description,
    String supplierId,
    String supplierName,
    String chartAccountId,
    String chartAccountName,
    String documentNumber,
    String competenceDate,
    String dueDate,
    Double amount,
    Double paidAmount,
    Double openAmount,
    Boolean overdue,
    String status,
    Integer installmentNumber,
    Integer installmentTotal,
    String goodsReceiptId,
    String notes,
    Instant createdAt,
    String recurringExpenseId,
    Boolean estimated) {
}
