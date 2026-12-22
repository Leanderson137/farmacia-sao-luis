package br.com.farmaciasaoluis.financeiro.gastosfixos.dto;

import java.math.BigDecimal;

import org.jspecify.annotations.Nullable;

/** Gasto fixo, com a conta a pagar do mês atual (current...) e quantas já foram pagas. */
public record GastoFixoResponse(
    String id,
    String description,
    String chartAccountId,
    String chartAccountName,
    @Nullable String supplierId,
    @Nullable String supplierName,
    BigDecimal amount,
    Integer dueDay,
    Boolean variableAmount,
    String startsOn,
    @Nullable String endsOn,
    Boolean active,
    @Nullable String notes,
    @Nullable String currentPayableId,
    @Nullable String currentStatus,
    @Nullable String currentDueDate,
    @Nullable BigDecimal currentAmount,
    @Nullable Boolean currentEstimated,
    Integer paidCount) {
}
