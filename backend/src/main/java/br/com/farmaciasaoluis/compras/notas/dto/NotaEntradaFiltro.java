package br.com.farmaciasaoluis.compras.notas.dto;

import br.com.farmaciasaoluis.comum.validacao.DataValida;
import br.com.farmaciasaoluis.comum.validacao.Formatos;
import jakarta.validation.constraints.Pattern;

/** Filtros da lista de notas (parâmetros da URL): fornecedor e período de emissão. */
public record NotaEntradaFiltro(
    @Pattern(regexp = Formatos.UUID, message = "O fornecedor é inválido.")
    String supplierId,

    @DataValida(campo = "A data inicial")
    String start,

    @DataValida(campo = "A data final")
    String end) {
}
