package br.com.farmaciasaoluis.vendas.venda.dto;

import java.time.Instant;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** Comprovante da venda: a venda, os itens (por lote), os pagamentos, as devoluções e a receita retida. */
public record ComprovanteResponse(
    @JsonUnwrapped Venda venda,
    List<Item> items,
    List<Pagamento> payments,
    List<Devolucao> returns,
    Receita prescription) {

    public record Venda(
        String id,
        String saleNumber,
        String customerName,
        String customerCpf,
        Double subtotal,
        Double campaignDiscountTotal,
        Double itemDiscountTotal,
        Double saleDiscountTotal,
        Double discountTotal,
        Double total,
        Double costTotal,
        String status,
        Instant soldAt,
        String cancelReason,
        Instant cancelledAt,
        String sellerName,
        String fiscalStatus) {
    }

    public record Item(
        String id,
        String productName,
        String productId,
        String lotNumber,
        String expirationDate,
        Integer quantity,
        Integer returnedQuantity,
        Double unitPrice,
        Double unitCost,
        String campaignName,
        Double campaignDiscountAmount,
        Double discountAmount,
        Double saleDiscountAmount,
        Double lineTotal) {
    }

    public record Pagamento(
        String method,
        Double amount,
        Double amountReceived,
        Double changeGiven,
        Integer installments,
        String cardBrand,
        String authorizationCode,
        String nsu) {
    }

    public record Devolucao(String returnNumber, String kind, String reason, String refundMethod, Double refundAmount,
                            Instant createdAt, String userName) {
    }

    public record Receita(
        String prescriptionType,
        String prescriptionNumber,
        String issueDate,
        String prescriberName,
        String prescriberCouncil,
        String prescriberCouncilNumber,
        String prescriberUf,
        String patientName,
        String buyerName) {
    }
}
