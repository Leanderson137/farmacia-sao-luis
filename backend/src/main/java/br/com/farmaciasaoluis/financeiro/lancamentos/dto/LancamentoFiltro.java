package br.com.farmaciasaoluis.financeiro.lancamentos.dto;

import br.com.farmaciasaoluis.comum.validacao.DataValida;
import br.com.farmaciasaoluis.comum.validacao.Formatos;
import jakarta.validation.constraints.Pattern;

/** Filtros do extrato (parâmetros da URL): conta e período. */
public record LancamentoFiltro(
    @Pattern(regexp = Formatos.UUID, message = "A conta é inválida.")
    String accountId,

    @DataValida(campo = "A data inicial")
    String start,

    @DataValida(campo = "A data final")
    String end) {
}
