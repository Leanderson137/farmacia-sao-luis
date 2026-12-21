package br.com.farmaciasaoluis.estoque.inventario.dto;

import br.com.farmaciasaoluis.comum.validacao.Formatos;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Abertura de inventário: de todos os lotes ou só de uma categoria. */
public record InventarioRequest(
    @NotBlank(message = "Informe a descrição do inventário.")
    @Size(max = 120, message = "A descrição do inventário deve ter no máximo 120 caracteres.")
    String description,

    @Pattern(regexp = Formatos.UUID, message = "A categoria é inválido.")
    String categoryId) {
}
