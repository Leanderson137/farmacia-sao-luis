package br.com.farmaciasaoluis.configuracoes.fiscal.dto;

import java.time.Instant;

/** NFC-e de uma venda, com o número e o total da venda. */
public record NotaFiscalResponse(
    String id,
    String status,
    Integer model,
    Integer series,
    Integer number,
    String accessKey,
    String protocol,
    String statusMessage,
    Integer attempts,
    Instant issuedAt,
    Instant createdAt,
    String saleNumber,
    Double total,
    Instant soldAt,
    String saleStatus) {
}
