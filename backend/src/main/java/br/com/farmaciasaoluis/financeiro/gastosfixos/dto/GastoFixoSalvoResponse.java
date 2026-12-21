package br.com.farmaciasaoluis.financeiro.gastosfixos.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/** O gasto fixo salvo (e, ao pausar ou retomar, se ficou ativo). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record GastoFixoSalvoResponse(String id, Boolean active) {
}
