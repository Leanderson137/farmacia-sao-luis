package br.com.farmaciasaoluis.produtos.cadastro.dto;

/** Resultado da busca por código de barras ou código interno: product é null quando não encontra. */
public record ProdutoPorCodigoResponse(ProdutoResponse product) {
}
