package br.com.farmaciasaoluis.comum.web;

/** Resposta só com uma mensagem para a tela (ex.: "Lote descartado e saldo baixado como perda."). */
public record MensagemResponse(String message) {
}
