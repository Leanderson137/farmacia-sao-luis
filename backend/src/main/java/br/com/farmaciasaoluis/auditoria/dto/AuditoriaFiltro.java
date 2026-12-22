package br.com.farmaciasaoluis.auditoria.dto;

import org.hibernate.validator.constraints.Range;

/** Filtros da trilha de auditoria (parâmetros da URL, todos opcionais). limit: até 1000, padrão 200. */
public record AuditoriaFiltro(String entity, String entityId, String userId, String start, String end,
    @Range(min = 1, max = 1000, message = "O limite deve ser de 1 a 1000 registros.") Integer limit) {
}
