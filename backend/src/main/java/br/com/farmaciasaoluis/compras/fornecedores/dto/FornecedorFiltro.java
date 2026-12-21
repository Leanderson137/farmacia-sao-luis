package br.com.farmaciasaoluis.compras.fornecedores.dto;

/** Filtros da lista de fornecedores (parâmetros da URL): search (nome ou CNPJ) e active=all para ver também os inativos. */
public record FornecedorFiltro(String search, String active) {
}
