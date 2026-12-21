package br.com.farmaciasaoluis.controlados.dto;

/** Saldo de um produto antes do período do livro. */
public record SaldoInicialResponse(String productId, Integer balance) {
}
