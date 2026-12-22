package br.com.farmaciasaoluis.produtos.cadastro.dto;

import org.jspecify.annotations.Nullable;

/** Resultado da busca por código de barras ou código interno: product é null quando não encontra. */
public record ProdutoPorCodigoResponse(@Nullable ProdutoResponse product) {
}
