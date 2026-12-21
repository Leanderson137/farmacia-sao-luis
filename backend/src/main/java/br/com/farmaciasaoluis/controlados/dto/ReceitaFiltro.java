package br.com.farmaciasaoluis.controlados.dto;

import br.com.farmaciasaoluis.comum.validacao.DataValida;

/** Filtros das receitas retidas (parâmetros da URL): período e busca por paciente, prescritor ou comprador. */
public record ReceitaFiltro(
    @DataValida(campo = "A data inicial")
    String start,

    @DataValida(campo = "A data final")
    String end,

    String search) {
}
