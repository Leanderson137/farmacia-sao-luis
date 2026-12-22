package br.com.farmaciasaoluis.relatorios.dto;

import java.math.BigDecimal;

/** Lote vencido ou a vencer. daysToExpire negativo = já venceu. */
public record AVencerResponse(
    String lotId,
    String productId,
    String productName,
    String lotNumber,
    String expirationDate,
    Integer daysToExpire,
    Integer quantity,
    BigDecimal costValue,
    BigDecimal saleValue) {
}
