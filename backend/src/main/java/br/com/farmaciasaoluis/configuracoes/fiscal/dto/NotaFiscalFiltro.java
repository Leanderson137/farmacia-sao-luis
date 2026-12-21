package br.com.farmaciasaoluis.configuracoes.fiscal.dto;

import br.com.farmaciasaoluis.comum.validacao.DataValida;
import br.com.farmaciasaoluis.comum.validacao.UmDe;

/** Filtros da fila de NFC-e (parâmetros da URL): situação e período da venda. */
public record NotaFiscalFiltro(
    @UmDe(value = {"pending", "processing", "authorized", "rejected", "contingency", "cancelled", "not_required"}, message = "O status é inválido.")
    String status,

    @DataValida(campo = "A data inicial")
    String start,

    @DataValida(campo = "A data final")
    String end) {
}
