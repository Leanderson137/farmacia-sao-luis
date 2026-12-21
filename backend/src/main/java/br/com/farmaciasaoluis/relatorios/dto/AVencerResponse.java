package br.com.farmaciasaoluis.relatorios.dto;

/** Lote vencido ou a vencer. daysToExpire negativo = já venceu. */
public record AVencerResponse(
    String lotId,
    String productId,
    String productName,
    String lotNumber,
    String expirationDate,
    Integer daysToExpire,
    Integer quantity,
    Double costValue,
    Double saleValue) {
}
