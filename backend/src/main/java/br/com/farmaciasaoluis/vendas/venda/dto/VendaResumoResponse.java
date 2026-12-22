package br.com.farmaciasaoluis.vendas.venda.dto;

import java.math.BigDecimal;
import java.time.Instant;

import org.jspecify.annotations.Nullable;

/** Uma venda do histórico. */
public record VendaResumoResponse(
    String id,
    String saleNumber,
    @Nullable String customerName,
    @Nullable String customerCpf,
    BigDecimal total,
    BigDecimal costTotal,
    String status,
    Instant soldAt,
    @Nullable String paymentMethods,
    Integer productCount,
    @Nullable String fiscalStatus,
    String sellerName) {
}
