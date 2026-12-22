package br.com.farmaciasaoluis.vendas.venda.dto;

import java.math.BigDecimal;
import java.time.Instant;

import org.jspecify.annotations.Nullable;

/** A venda registrada, para o comprovante do caixa. fiscalStatus: a NFC-e fica pendente na fila. */
public record VendaRegistradaResponse(
    String id,
    Long saleNumber,
    @Nullable String customerName,
    @Nullable String customerCpf,
    BigDecimal subtotal,
    BigDecimal campaignDiscountTotal,
    BigDecimal discountTotal,
    BigDecimal total,
    String paymentMethod,
    BigDecimal cashReceived,
    BigDecimal changeGiven,
    Instant soldAt,
    @Nullable String fiscalStatus) {
}
