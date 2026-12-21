package br.com.farmaciasaoluis.controlados.dto;

import java.time.Instant;

/** Uma movimentação do livro de controlados, com a nota (entrada) ou a receita (venda). */
public record MovimentoControladoResponse(
    String id,
    Instant movedAt,
    String type,
    Integer quantityDelta,
    Integer lotBalanceAfter,
    String reason,
    String lossReason,
    String productId,
    String productName,
    String activeIngredient,
    String concentration,
    String presentation,
    String controlList,
    String anvisaRegistration,
    String lotNumber,
    String expirationDate,
    String userName,
    String invoiceNumber,
    String supplierName,
    String saleNumber,
    String prescriptionType,
    String prescriptionNumber,
    String prescriptionDate,
    String prescriberName,
    String prescriberCouncil,
    String prescriberCouncilNumber,
    String prescriberUf,
    String patientName,
    String buyerName,
    String buyerDocumentType,
    String buyerDocument) {
}
