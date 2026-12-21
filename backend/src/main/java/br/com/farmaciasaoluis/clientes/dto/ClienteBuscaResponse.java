package br.com.farmaciasaoluis.clientes.dto;

/** Resultado da busca pelo CPF: customer é null quando o CPF não tem cadastro. */
public record ClienteBuscaResponse(ClienteResponse customer) {
}
