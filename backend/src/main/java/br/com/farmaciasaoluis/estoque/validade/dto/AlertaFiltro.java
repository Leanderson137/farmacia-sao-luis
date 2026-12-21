package br.com.farmaciasaoluis.estoque.validade.dto;

import br.com.farmaciasaoluis.comum.validacao.UmDe;

/** Filtros dos alertas (parâmetros da URL): seen=true/false e level=attention/critical. */
public record AlertaFiltro(
    String seen,

    @UmDe(value = {"attention", "critical"}, message = "O nível é inválido.")
    String level) {
}
