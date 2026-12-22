package br.com.farmaciasaoluis.controlados.dto;

import java.time.Instant;

import org.jspecify.annotations.Nullable;

/** Uma movimentação do livro de controlados, com a nota (entrada) ou a receita (venda). */
public record MovimentoControladoResponse(
    String id,
    Instant movedAt,
    String type,
    Integer quantityDelta,
    Integer lotBalanceAfter,
    @Nullable String reason,
    @Nullable String lossReason,
    String productId,
    String productName,
    @Nullable String activeIngredient,
    @Nullable String concentration,
    @Nullable String presentation,
    String controlList,
    @Nullable String anvisaRegistration,
    String lotNumber,
    String expirationDate,
    String userName,
    @Nullable String invoiceNumber,
    @Nullable String supplierName,
    @Nullable String saleNumber,
    @Nullable String prescriptionType,
    @Nullable String prescriptionNumber,
    @Nullable String prescriptionDate,
    @Nullable String prescriberName,
    @Nullable String prescriberCouncil,
    @Nullable String prescriberCouncilNumber,
    @Nullable String prescriberUf,
    @Nullable String patientName,
    @Nullable String buyerName,
    @Nullable String buyerDocumentType,
    @Nullable String buyerDocument) {
}
