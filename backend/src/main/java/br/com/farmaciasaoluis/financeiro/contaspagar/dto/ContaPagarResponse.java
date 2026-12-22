package br.com.farmaciasaoluis.financeiro.contaspagar.dto;

import java.math.BigDecimal;
import java.time.Instant;

import org.jspecify.annotations.Nullable;

/** Conta a pagar. status: open, partial, paid ou cancelled; overdue = pendente e já vencida. */
public record ContaPagarResponse(
    String id,
    String description,
    @Nullable String supplierId,
    @Nullable String supplierName,
    String chartAccountId,
    String chartAccountName,
    @Nullable String documentNumber,
    String competenceDate,
    String dueDate,
    BigDecimal amount,
    BigDecimal paidAmount,
    BigDecimal openAmount,
    Boolean overdue,
    String status,
    Integer installmentNumber,
    Integer installmentTotal,
    @Nullable String goodsReceiptId,
    @Nullable String notes,
    Instant createdAt,
    @Nullable String recurringExpenseId,
    Boolean estimated) {
}
