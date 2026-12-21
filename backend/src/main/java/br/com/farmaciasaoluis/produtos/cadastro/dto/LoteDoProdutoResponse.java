package br.com.farmaciasaoluis.produtos.cadastro.dto;

import java.time.Instant;

/** Um lote do produto, na tela de detalhe. status: active, expiring_soon, expired ou discarded. */
public record LoteDoProdutoResponse(
    String id,
    String lotNumber,
    String manufactureDate,
    String expirationDate,
    Integer quantity,
    Double unitCost,
    String status,
    Instant receivedAt,
    String supplierName,
    String supplierLegalName) {
}
