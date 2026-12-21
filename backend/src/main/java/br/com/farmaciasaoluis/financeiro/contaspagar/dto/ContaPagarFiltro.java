package br.com.farmaciasaoluis.financeiro.contaspagar.dto;

import br.com.farmaciasaoluis.comum.validacao.DataValida;
import br.com.farmaciasaoluis.comum.validacao.Formatos;
import br.com.farmaciasaoluis.comum.validacao.UmDe;
import jakarta.validation.constraints.Pattern;

/** Filtros da lista (parâmetros da URL). status: pending, overdue, open, partial, paid ou cancelled. Datas = vencimento. */
public record ContaPagarFiltro(
    @UmDe(value = {"pending", "overdue", "open", "partial", "paid", "cancelled"}, message = "O status é inválido.")
    String status,

    @DataValida(campo = "A data inicial")
    String start,

    @DataValida(campo = "A data final")
    String end,

    @Pattern(regexp = Formatos.UUID, message = "O fornecedor é inválido.")
    String supplierId) {
}
