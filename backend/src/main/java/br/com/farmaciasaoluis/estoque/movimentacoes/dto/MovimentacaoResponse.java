package br.com.farmaciasaoluis.estoque.movimentacoes.dto;

import java.time.Instant;

/** Uma movimentação do histórico, com o lote, o produto e quem fez. */
public record MovimentacaoResponse(
    String id,
    String type,
    Integer quantityDelta,
    Integer balanceAfter,
    Integer balanceBefore,
    Double unitCost,
    Double totalCost,
    String lossReason,
    String reason,
    String refType,
    String refId,
    Instant movedAt,
    String lotId,
    String lotNumber,
    String expirationDate,
    String productId,
    String productName,
    String barcode,
    String categoryName,
    String userName) {
}
