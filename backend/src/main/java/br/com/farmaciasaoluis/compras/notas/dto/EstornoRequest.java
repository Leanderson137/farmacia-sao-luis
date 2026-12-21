package br.com.farmaciasaoluis.compras.notas.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Estorno de uma nota lançada por engano. */
public record EstornoRequest(
    @NotBlank(message = "Informe o motivo do estorno.")
    @Size(max = 300, message = "O motivo do estorno deve ter no máximo 300 caracteres.")
    String reason) {
}
