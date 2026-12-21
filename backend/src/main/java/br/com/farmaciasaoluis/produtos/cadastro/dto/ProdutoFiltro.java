package br.com.farmaciasaoluis.produtos.cadastro.dto;

import br.com.farmaciasaoluis.comum.validacao.Formatos;
import jakarta.validation.constraints.Pattern;

/**
 * Filtros da lista de produtos (parâmetros da URL, todos opcionais).
 *
 * @param search     código de barras, código interno ou palavras do nome, princípio ativo ou fabricante
 * @param situation  low (abaixo do mínimo), out (sem estoque), expiring, expired, controlled ou inactive
 * @param active     true (padrão), false ou all
 * @param lowStock   "true" = situation low (forma antiga)
 * @param controlled "true" = situation controlled (forma antiga)
 * @param limit      até 500 por página (padrão 500), ou "all" para exportar
 * @param sort       stock, level, expiry ou value
 */
public record ProdutoFiltro(
    String search,
    @Pattern(regexp = Formatos.UUID, message = "A categoria é inválido.") String categoryId,
    String active,
    String controlled,
    String lowStock,
    String situation,
    String limit,
    String offset,
    String sort) {
}
