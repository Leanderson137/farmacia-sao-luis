package br.com.farmaciasaoluis.compras.notas.dto;

import java.math.BigDecimal;

/** Um produto da nota, com o lote em que entrou. landedUnitCost = custo com frete, despesas e desconto rateados. */
public record NotaEntradaItemResponse(
    String id,
    String productId,
    String productName,
    String lotId,
    String lotNumber,
    String expirationDate,
    Integer quantity,
    BigDecimal invoiceUnitCost,
    BigDecimal landedUnitCost,
    BigDecimal total) {
}
