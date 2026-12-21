package br.com.farmaciasaoluis.compras.notas.dto;

/** Um produto da nota, com o lote em que entrou. landedUnitCost = custo com frete, despesas e desconto rateados. */
public record NotaEntradaItemResponse(
    String id,
    String productId,
    String productName,
    String lotId,
    String lotNumber,
    String expirationDate,
    Integer quantity,
    Double invoiceUnitCost,
    Double landedUnitCost,
    Double total) {
}
