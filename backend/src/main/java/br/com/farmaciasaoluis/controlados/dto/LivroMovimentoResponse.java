package br.com.farmaciasaoluis.controlados.dto;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** Movimentação do livro com o saldo do produto depois dela. */
public record LivroMovimentoResponse(@JsonUnwrapped MovimentoControladoResponse movimento, Long productBalanceAfter) {
}
