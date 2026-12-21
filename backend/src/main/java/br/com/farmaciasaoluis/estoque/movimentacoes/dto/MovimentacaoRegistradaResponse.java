package br.com.farmaciasaoluis.estoque.movimentacoes.dto;

/** A movimentação manual registrada: quanto mudou e o saldo do lote depois. */
public record MovimentacaoRegistradaResponse(String id, Long quantityDelta, Integer balanceAfter) {
}
