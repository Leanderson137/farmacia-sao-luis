package br.com.farmaciasaoluis.vendas.venda.dto;

import br.com.farmaciasaoluis.comum.validacao.DataValida;
import br.com.farmaciasaoluis.comum.validacao.UmDe;

/** Filtros do histórico (parâmetros da URL): busca por número ou CPF, um dia, um período e a situação. */
public record VendaFiltro(
    String search,

    @DataValida(campo = "A data")
    String date,

    @DataValida(campo = "A data inicial")
    String start,

    @DataValida(campo = "A data final")
    String end,

    @UmDe(value = {"completed", "cancelled", "partially_returned", "returned"}, message = "O status é inválido.")
    String status) {
}
