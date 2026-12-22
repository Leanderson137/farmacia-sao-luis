package br.com.farmaciasaoluis.produtos.categorias.dto;

import org.jspecify.annotations.Nullable;

/** Categoria de produto, como a tela recebe. */
public record CategoriaResponse(String id, String name, @Nullable String description) {
}
