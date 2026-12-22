package br.com.farmaciasaoluis.financeiro.gastosfixos.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/** O gasto fixo salvo (e, ao pausar ou retomar, se ficou ativo). */
public record GastoFixoSalvoResponse(String id, @JsonInclude(JsonInclude.Include.NON_NULL) Boolean active) {
}
