package br.com.farmaciasaoluis.financeiro.fluxocaixa.dto;

import br.com.farmaciasaoluis.comum.validacao.DataValida;

/** Período do fluxo de caixa (parâmetros da URL). Padrão: do dia 1 do mês até daqui a 30 dias. */
public record FluxoCaixaFiltro(
    @DataValida(campo = "A data inicial")
    String start,

    @DataValida(campo = "A data final")
    String end) {
}
