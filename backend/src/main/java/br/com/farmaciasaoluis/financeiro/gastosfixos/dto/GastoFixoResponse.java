package br.com.farmaciasaoluis.financeiro.gastosfixos.dto;

/** Gasto fixo, com a conta a pagar do mês atual (current...) e quantas já foram pagas. */
public record GastoFixoResponse(
    String id,
    String description,
    String chartAccountId,
    String chartAccountName,
    String supplierId,
    String supplierName,
    Double amount,
    Integer dueDay,
    Boolean variableAmount,
    String startsOn,
    String endsOn,
    Boolean active,
    String notes,
    String currentPayableId,
    String currentStatus,
    String currentDueDate,
    Double currentAmount,
    Boolean currentEstimated,
    Integer paidCount) {
}
