package br.com.farmaciasaoluis.compras.fornecedores.dto;

import java.time.Instant;

/** Fornecedor, com o total a pagar em aberto e a data da última compra. */
public record FornecedorResponse(
    String id,
    String cnpj,
    String legalName,
    String tradeName,
    String stateRegistration,
    String phone,
    String email,
    String contactName,
    Integer leadTimeDays,
    Integer paymentTermsDays,
    String notes,
    Boolean active,
    Instant createdAt,
    Double openPayables,
    Instant lastPurchaseAt) {
}
