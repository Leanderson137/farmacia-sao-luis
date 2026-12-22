package br.com.farmaciasaoluis.compras.notas.dto;

import java.math.BigDecimal;
import java.time.Instant;

import org.jspecify.annotations.Nullable;

/** Nota de entrada. status: posted (lançada) ou cancelled (estornada). */
public record NotaEntradaResponse(
    String id,
    String receiptNumber,
    String supplierId,
    String supplierName,
    @Nullable String purchaseOrderId,
    @Nullable String orderNumber,
    String invoiceNumber,
    @Nullable String invoiceSeries,
    @Nullable String invoiceKey,
    String issueDate,
    BigDecimal productsTotal,
    BigDecimal freight,
    BigDecimal otherCosts,
    BigDecimal discount,
    BigDecimal total,
    String status,
    @Nullable String notes,
    Instant receivedAt,
    String createdByName) {
}
