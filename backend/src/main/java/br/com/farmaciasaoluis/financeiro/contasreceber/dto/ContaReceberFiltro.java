package br.com.farmaciasaoluis.financeiro.contasreceber.dto;

import br.com.farmaciasaoluis.comum.validacao.DataValida;
import br.com.farmaciasaoluis.comum.validacao.UmDe;

/** Filtros da lista (parâmetros da URL). status: pending, overdue, open, partial, received ou cancelled. */
public record ContaReceberFiltro(
    @UmDe(value = {"pending", "overdue", "open", "partial", "received", "cancelled"}, message = "O status é inválido.")
    String status,

    @DataValida(campo = "A data inicial")
    String start,

    @DataValida(campo = "A data final")
    String end,

    @UmDe(value = {"pix", "debito", "credito", "boleto", "outro"}, message = "A forma é inválida.")
    String method) {
}
