package br.com.farmaciasaoluis.relatorios.dto;

import org.hibernate.validator.constraints.Range;

/** Lotes vencidos ou que vencem nos próximos N dias (padrão 60). */
public record AVencerFiltro(
    @Range(min = 1, max = 730, message = "Os dias deve ser um número inteiro entre 1 e 730.")
    Integer days) {
}
