package br.com.farmaciasaoluis.clientes.dto;

import org.jspecify.annotations.Nullable;

import br.com.farmaciasaoluis.clientes.ClienteEntity;

/** Cliente, como a tela recebe. */
public record ClienteResponse(String id, String name, String cpf, @Nullable String phone) {

    public static ClienteResponse de(ClienteEntity cliente) {
        return new ClienteResponse(cliente.getId().toString(), cliente.getNome(), cliente.getCpf(), cliente.getTelefone());
    }
}
