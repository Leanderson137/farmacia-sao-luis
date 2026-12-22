package br.com.farmaciasaoluis.financeiro.contasreceber.dto;

import java.math.BigDecimal;
import java.time.Instant;

import org.jspecify.annotations.Nullable;

/** Conta a receber. amount = grossAmount − feeAmount. status: open, partial, received ou cancelled. */
public record ContaReceberResponse(
    String id,
    String description,
    @Nullable String customerId,
    @Nullable String customerName,
    String chartAccountId,
    String chartAccountName,
    @Nullable String method,
    String competenceDate,
    String dueDate,
    BigDecimal grossAmount,
    BigDecimal feeAmount,
    BigDecimal amount,
    BigDecimal receivedAmount,
    BigDecimal openAmount,
    Boolean overdue,
    String status,
    @Nullable String saleId,
    @Nullable String saleNumber,
    @Nullable String notes,
    Instant createdAt) {
}
