package br.com.farmaciasaoluis.estoque.validade.dto;

import java.time.Instant;

/** Alerta de validade, com o lote e o produto. level: attention ou critical. */
public record AlertaResponse(
    String id,
    String level,
    Boolean seen,
    Instant triggeredAt,
    String lotId,
    String lotNumber,
    String expirationDate,
    Integer quantity,
    String productId,
    String productName) {
}
