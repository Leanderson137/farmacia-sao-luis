package br.com.farmaciasaoluis.clientes.dto;

import br.com.farmaciasaoluis.comum.util.Textos;
import br.com.farmaciasaoluis.comum.validacao.Cpf;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cadastro rápido do cliente no caixa. O CPF pode vir com pontos e traço. */
public record ClienteRequest(
    @NotBlank(message = "Informe o nome do cliente.")
    @Size(max = 160, message = "O nome do cliente deve ter no máximo 160 caracteres.")
    String name,

    @Cpf
    String cpf,

    @Size(max = 30, message = "O telefone deve ter no máximo 30 caracteres.")
    String phone) {

    public ClienteRequest {
        cpf = Textos.somenteNumeros(cpf);
    }
}
