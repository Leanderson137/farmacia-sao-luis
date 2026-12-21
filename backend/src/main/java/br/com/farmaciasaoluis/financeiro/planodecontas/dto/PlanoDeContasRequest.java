package br.com.farmaciasaoluis.financeiro.planodecontas.dto;

import br.com.farmaciasaoluis.comum.validacao.UmDe;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Nova categoria do plano de contas. */
public record PlanoDeContasRequest(
    @NotBlank(message = "Informe o código.")
    @Size(max = 20, message = "O código deve ter no máximo 20 caracteres.")
    String code,

    @NotBlank(message = "Informe o nome.")
    @Size(max = 120, message = "O nome deve ter no máximo 120 caracteres.")
    String name,

    @NotNull(message = "Selecione o tipo.")
    @UmDe(value = {"revenue", "expense"}, message = "O tipo é inválido.")
    String kind,

    @NotNull(message = "Selecione a linha da DRE.")
    @UmDe(value = {"receita_bruta", "deducoes", "cmv", "despesa_pessoal", "despesa_ocupacao", "despesa_administrativa",
        "despesa_comercial", "despesa_financeira", "receita_financeira", "outras_receitas", "outras_despesas", "nao_operacional"},
        message = "A linha da DRE é inválido.")
    String dreGroup) {
}
