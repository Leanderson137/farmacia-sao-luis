package br.com.farmaciasaoluis.relatorios.dto;

import br.com.farmaciasaoluis.comum.validacao.DataValida;

/** Período do relatório (parâmetros da URL). Sem datas, vale até hoje, nos últimos 30 ou 90 dias conforme o relatório. */
public record PeriodoFiltro(
    @DataValida(campo = "A data inicial")
    String start,

    @DataValida(campo = "A data final")
    String end) {
}
