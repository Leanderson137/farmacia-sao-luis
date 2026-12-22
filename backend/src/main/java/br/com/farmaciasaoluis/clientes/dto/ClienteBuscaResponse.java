package br.com.farmaciasaoluis.clientes.dto;

import org.jspecify.annotations.Nullable;

/** Resultado da busca pelo CPF: customer é null quando o CPF não tem cadastro. */
public record ClienteBuscaResponse(@Nullable ClienteResponse customer) {
}
