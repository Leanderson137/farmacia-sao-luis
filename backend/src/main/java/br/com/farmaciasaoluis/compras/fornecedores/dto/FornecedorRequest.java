package br.com.farmaciasaoluis.compras.fornecedores.dto;

import java.util.Objects;

import org.hibernate.validator.constraints.Range;

import br.com.farmaciasaoluis.comum.util.Textos;
import br.com.farmaciasaoluis.comum.validacao.Cnpj;
import br.com.farmaciasaoluis.comum.validacao.Digitos;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Cadastro do fornecedor. O CNPJ pode vir com pontuação. Prazos vazios ficam com o padrão
 * (3 dias de entrega e 30 de pagamento).
 */
public record FornecedorRequest(
    @NotNull(message = "Informe o CNPJ.")
    @Digitos(value = 14, message = "O CNPJ deve ter 14 dígitos.")
    @Cnpj
    String cnpj,

    @Size(max = 160, message = "O e-mail deve ter no máximo 160 caracteres.")
    @Pattern(regexp = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$", message = "Informe um e-mail válido.")
    String email,

    @NotBlank(message = "Informe a razão social.")
    @Size(max = 200, message = "A razão social deve ter no máximo 200 caracteres.")
    String legalName,

    @Size(max = 200, message = "O nome fantasia deve ter no máximo 200 caracteres.")
    String tradeName,

    @Size(max = 30, message = "A inscrição estadual deve ter no máximo 30 caracteres.")
    String stateRegistration,

    @Size(max = 30, message = "O telefone deve ter no máximo 30 caracteres.")
    String phone,

    @Size(max = 120, message = "O contato deve ter no máximo 120 caracteres.")
    String contactName,

    @NotNull(message = "Informe o prazo de entrega.")
    @Range(min = 0, max = 120, message = "O prazo de entrega deve ser um número inteiro entre 0 e 120.")
    Integer leadTimeDays,

    @NotNull(message = "Informe o prazo de pagamento.")
    @Range(min = 0, max = 365, message = "O prazo de pagamento deve ser um número inteiro entre 0 e 365.")
    Integer paymentTermsDays,

    @Size(max = 1000, message = "A observação deve ter no máximo 1000 caracteres.")
    String notes,

    Boolean active) {

    public FornecedorRequest {
        cnpj = Textos.somenteNumeros(cnpj);
        leadTimeDays = Objects.requireNonNullElse(leadTimeDays, 3);
        paymentTermsDays = Objects.requireNonNullElse(paymentTermsDays, 30);
        active = Objects.requireNonNullElse(active, true);
    }
}
