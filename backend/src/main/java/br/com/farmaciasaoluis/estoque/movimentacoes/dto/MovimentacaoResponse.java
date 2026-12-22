package br.com.farmaciasaoluis.estoque.movimentacoes.dto;

import java.math.BigDecimal;
import java.time.Instant;

import org.jspecify.annotations.Nullable;

/** Uma movimentação do histórico, com o lote, o produto e quem fez. */
public record MovimentacaoResponse(
    String id,
    String type,
    Integer quantityDelta,
    Integer balanceAfter,
    Integer balanceBefore,
    BigDecimal unitCost,
    BigDecimal totalCost,
    @Nullable String lossReason,
    @Nullable String reason,
    @Nullable String refType,
    @Nullable String refId,
    Instant movedAt,
    String lotId,
    String lotNumber,
    String expirationDate,
    String productId,
    String productName,
    @Nullable String barcode,
    String categoryName,
    String userName) {
}
