package br.com.farmaciasaoluis.financeiro.lancamentos.dto;

import org.jspecify.annotations.Nullable;

import com.fasterxml.jackson.annotation.JsonInclude;

/** O lançamento criado: id (lançamento avulso) ou transferGroup (transferência, que gera dois lançamentos). */
public record LancamentoCriadoResponse(
    @JsonInclude(JsonInclude.Include.NON_NULL) @Nullable String id,
    @JsonInclude(JsonInclude.Include.NON_NULL) @Nullable String transferGroup) {
}
