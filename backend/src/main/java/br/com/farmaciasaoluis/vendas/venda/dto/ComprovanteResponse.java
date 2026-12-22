package br.com.farmaciasaoluis.vendas.venda.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** Comprovante da venda: a venda, os itens (por lote), os pagamentos, as devoluções e a receita retida. */
public record ComprovanteResponse(
    @JsonUnwrapped Venda venda,
    List<Item> items,
    List<Pagamento> payments,
    List<Devolucao> returns,
    @Nullable Receita prescription) {

    public record Venda(
        String id,
        String saleNumber,
        @Nullable String customerName,
        @Nullable String customerCpf,
        BigDecimal subtotal,
        BigDecimal campaignDiscountTotal,
        BigDecimal itemDiscountTotal,
        BigDecimal saleDiscountTotal,
        BigDecimal discountTotal,
        BigDecimal total,
        BigDecimal costTotal,
        String status,
        Instant soldAt,
        @Nullable String cancelReason,
        @Nullable Instant cancelledAt,
        String sellerName,
        @Nullable String fiscalStatus) {
    }

    public record Item(
        String id,
        String productName,
        String productId,
        String lotNumber,
        String expirationDate,
        Integer quantity,
        Integer returnedQuantity,
        BigDecimal unitPrice,
        BigDecimal unitCost,
        @Nullable String campaignName,
        BigDecimal campaignDiscountAmount,
        BigDecimal discountAmount,
        BigDecimal saleDiscountAmount,
        BigDecimal lineTotal) {
    }

    public record Pagamento(
        String method,
        BigDecimal amount,
        BigDecimal amountReceived,
        BigDecimal changeGiven,
        Integer installments,
        @Nullable String cardBrand,
        @Nullable String authorizationCode,
        @Nullable String nsu) {
    }

    public record Devolucao(String returnNumber, String kind, String reason, String refundMethod, BigDecimal refundAmount,
                            Instant createdAt, String userName) {
    }

    public record Receita(
        String prescriptionType,
        @Nullable String prescriptionNumber,
        String issueDate,
        String prescriberName,
        String prescriberCouncil,
        String prescriberCouncilNumber,
        String prescriberUf,
        String patientName,
        String buyerName) {
    }
}
