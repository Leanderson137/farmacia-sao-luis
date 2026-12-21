package br.com.farmaciasaoluis.anvisa.catalogo.dto;

import br.com.farmaciasaoluis.comum.validacao.Valor;

/** "Cadastrar todos": estoque mínimo (padrão 20) e dias de alerta de validade (padrão 15) dos produtos novos. */
public record CadastroEmMassaRequest(
    @Valor(min = 0, max = 1e15, message = "Estoque mínimo inválido.")
    Double minimumStock,

    @Valor(min = 1, max = 1e15, message = "Dias de alerta de validade inválidos.")
    Double alertDaysBeforeExpiry) {
}
