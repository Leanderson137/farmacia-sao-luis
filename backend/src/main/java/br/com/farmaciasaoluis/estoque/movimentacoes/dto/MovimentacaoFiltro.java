package br.com.farmaciasaoluis.estoque.movimentacoes.dto;

import org.hibernate.validator.constraints.Range;

import br.com.farmaciasaoluis.comum.validacao.DataValida;
import br.com.farmaciasaoluis.comum.validacao.Formatos;
import br.com.farmaciasaoluis.comum.validacao.UmDe;
import jakarta.validation.constraints.Pattern;

/** Filtros do histórico de movimentações (parâmetros da URL, todos opcionais). limit: padrão 500. */
public record MovimentacaoFiltro(
    @Pattern(regexp = Formatos.UUID, message = "O produto é inválido.")
    String productId,

    @Pattern(regexp = Formatos.UUID, message = "O lote é inválido.")
    String lotId,

    @UmDe(value = {"entry", "purchase", "sale", "sale_return", "supplier_return", "adjustment", "inventory", "loss"}, message = "O tipo é inválido.")
    String type,

    @DataValida(campo = "A data inicial")
    String start,

    @DataValida(campo = "A data final")
    String end,

    @Range(min = 1, max = 5000, message = "O limite deve ser um número inteiro entre 1 e 5000.")
    Integer limit) {
}
