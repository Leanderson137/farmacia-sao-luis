package br.com.farmaciasaoluis.produtos.cadastro.dto;

import java.math.BigDecimal;
import java.time.Instant;

import org.jspecify.annotations.Nullable;

/** Um lote do produto, na tela de detalhe. status: active, expiring_soon, expired ou discarded. */
public record LoteDoProdutoResponse(
    String id,
    String lotNumber,
    @Nullable String manufactureDate,
    String expirationDate,
    Integer quantity,
    BigDecimal unitCost,
    String status,
    Instant receivedAt,
    @Nullable String supplierName,
    @Nullable String supplierLegalName) {
}
