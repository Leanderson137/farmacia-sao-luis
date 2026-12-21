package br.com.farmaciasaoluis.financeiro.dre.dto;

import br.com.farmaciasaoluis.comum.validacao.DataValida;

/** Período da DRE (parâmetros da URL). Padrão: do dia 1 do mês até hoje. */
public record DreFiltro(
    @DataValida(campo = "A data inicial")
    String start,

    @DataValida(campo = "A data final")
    String end) {
}
