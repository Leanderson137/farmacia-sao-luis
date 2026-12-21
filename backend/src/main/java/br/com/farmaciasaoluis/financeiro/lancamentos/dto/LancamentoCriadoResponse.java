package br.com.farmaciasaoluis.financeiro.lancamentos.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/** O lançamento criado: id (lançamento avulso) ou transferGroup (transferência, que gera dois lançamentos). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record LancamentoCriadoResponse(String id, String transferGroup) {
}
