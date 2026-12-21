package br.com.farmaciasaoluis.vendas.venda.dto;

import java.time.Instant;

/** Uma venda do histórico. */
public record VendaResumoResponse(
    String id,
    String saleNumber,
    String customerName,
    String customerCpf,
    Double total,
    Double costTotal,
    String status,
    Instant soldAt,
    String paymentMethods,
    Integer productCount,
    String fiscalStatus,
    String sellerName) {
}
