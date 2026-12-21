package br.com.farmaciasaoluis.controlados.dto;

import br.com.farmaciasaoluis.comum.validacao.DataValida;
import br.com.farmaciasaoluis.comum.validacao.Formatos;
import jakarta.validation.constraints.Pattern;

/** Filtros do livro (parâmetros da URL). Padrão: do dia 1 do mês até hoje, todos os produtos. */
public record LivroFiltro(
    @Pattern(regexp = Formatos.UUID, message = "O produto é inválido.")
    String productId,

    @DataValida(campo = "A data inicial")
    String start,

    @DataValida(campo = "A data final")
    String end) {
}
