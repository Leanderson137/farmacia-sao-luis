package br.com.farmaciasaoluis.produtos.cadastro.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** Detalhe do produto: os mesmos dados da lista e os lotes. */
public record ProdutoDetalheResponse(@JsonUnwrapped ProdutoResponse produto, List<LoteDoProdutoResponse> lots) {
}
