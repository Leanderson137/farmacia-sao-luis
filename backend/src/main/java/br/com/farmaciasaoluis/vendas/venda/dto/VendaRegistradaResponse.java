package br.com.farmaciasaoluis.vendas.venda.dto;

import java.time.Instant;

/** A venda registrada, para o comprovante do caixa. fiscalStatus: a NFC-e fica pendente na fila. */
public record VendaRegistradaResponse(
    String id,
    Long saleNumber,
    String customerName,
    String customerCpf,
    Double subtotal,
    Double campaignDiscountTotal,
    Double discountTotal,
    Double total,
    String paymentMethod,
    Double cashReceived,
    Double changeGiven,
    Instant soldAt,
    String fiscalStatus) {
}
