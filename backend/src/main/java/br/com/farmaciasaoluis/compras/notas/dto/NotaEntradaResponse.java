package br.com.farmaciasaoluis.compras.notas.dto;

import java.time.Instant;

/** Nota de entrada. status: posted (lançada) ou cancelled (estornada). */
public record NotaEntradaResponse(
    String id,
    String receiptNumber,
    String supplierId,
    String supplierName,
    String purchaseOrderId,
    String orderNumber,
    String invoiceNumber,
    String invoiceSeries,
    String invoiceKey,
    String issueDate,
    Double productsTotal,
    Double freight,
    Double otherCosts,
    Double discount,
    Double total,
    String status,
    String notes,
    Instant receivedAt,
    String createdByName) {
}
