package br.com.farmaciasaoluis.auditoria.dto;

/** Filtros da trilha de auditoria (parâmetros da URL, todos opcionais). limit: até 1000, padrão 200. */
public record AuditoriaFiltro(String entity, String entityId, String userId, String start, String end, String limit) {
}
