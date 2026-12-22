package br.com.farmaciasaoluis.compras.fornecedores.dto;

import java.math.BigDecimal;
import java.time.Instant;

import org.jspecify.annotations.Nullable;

/** Fornecedor, com o total a pagar em aberto e a data da última compra. */
public record FornecedorResponse(
    String id,
    String cnpj,
    String legalName,
    @Nullable String tradeName,
    @Nullable String stateRegistration,
    @Nullable String phone,
    @Nullable String email,
    @Nullable String contactName,
    Integer leadTimeDays,
    Integer paymentTermsDays,
    @Nullable String notes,
    Boolean active,
    Instant createdAt,
    BigDecimal openPayables,
    @Nullable Instant lastPurchaseAt) {
}
