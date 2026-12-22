package br.com.farmaciasaoluis.anvisa.catalogo.dto;

import org.hibernate.validator.constraints.Range;

/** "Cadastrar todos": estoque mínimo (padrão 20) e dias de alerta de validade (padrão 15) dos produtos novos. */
public record CadastroEmMassaRequest(
    @Range(min = 0, max = 1_000_000, message = "Estoque mínimo inválido.")
    Integer minimumStock,

    @Range(min = 1, max = 3650, message = "Dias de alerta de validade inválidos.")
    Integer alertDaysBeforeExpiry) {
}
