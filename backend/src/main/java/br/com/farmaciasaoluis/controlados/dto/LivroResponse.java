package br.com.farmaciasaoluis.controlados.dto;

import java.util.List;

/** Livro de registro de controlados do período: saldos iniciais e movimentações com saldo corrido. */
public record LivroResponse(String start, String end, List<SaldoInicialResponse> openingBalances, List<LivroMovimentoResponse> movements) {
}
