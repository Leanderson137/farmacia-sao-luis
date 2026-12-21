package br.com.farmaciasaoluis.financeiro.contaspagar.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cancelamento de uma conta a pagar em aberto. */
public record CancelamentoRequest(
    @NotBlank(message = "Informe o motivo do cancelamento.")
    @Size(max = 300, message = "O motivo do cancelamento deve ter no máximo 300 caracteres.")
    String reason) {
}
