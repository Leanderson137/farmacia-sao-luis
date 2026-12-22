package br.com.farmaciasaoluis.configuracoes.fiscal.dto;

import java.math.BigDecimal;
import java.time.Instant;

import org.jspecify.annotations.Nullable;

/** NFC-e de uma venda, com o número e o total da venda. */
public record NotaFiscalResponse(
    String id,
    String status,
    Integer model,
    @Nullable Integer series,
    @Nullable Integer number,
    @Nullable String accessKey,
    @Nullable String protocol,
    @Nullable String statusMessage,
    Integer attempts,
    @Nullable Instant issuedAt,
    Instant createdAt,
    String saleNumber,
    BigDecimal total,
    Instant soldAt,
    String saleStatus) {
}
