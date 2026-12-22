package br.com.farmaciasaoluis.financeiro.contaspagar.dto;

import java.math.BigDecimal;
import java.util.Objects;

import org.hibernate.validator.constraints.Range;

import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.comum.util.Dinheiro;
import br.com.farmaciasaoluis.comum.validacao.DataValida;
import br.com.farmaciasaoluis.comum.validacao.Formatos;
import br.com.farmaciasaoluis.comum.validacao.Valor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Nova conta a pagar, opcionalmente parcelada em N vezes mensais (o valor é dividido entre as parcelas).
 * Sem competência, vale o vencimento.
 */
public record ContaPagarRequest(
    @NotBlank(message = "Informe a descrição.")
    @Size(max = 200, message = "A descrição deve ter no máximo 200 caracteres.")
    String description,

    @NotNull(message = "Selecione a categoria (plano de contas).")
    @Pattern(regexp = Formatos.UUID, message = "A categoria (plano de contas) é inválida.")
    String chartAccountId,

    @Pattern(regexp = Formatos.UUID, message = "O fornecedor é inválido.")
    String supplierId,

    @NotNull(message = "Informe o valor.")
    @Valor(min = 0.01, message = "O valor deve estar entre 0,01 e 100.000.000.")
    BigDecimal amount,

    @NotNull(message = "Informe o vencimento.")
    @DataValida(campo = "O vencimento")
    String dueDate,

    @DataValida(campo = "A competência")
    String competenceDate,

    @NotNull(message = "Informe o número de parcelas.")
    @Range(min = 1, max = 60, message = "O número de parcelas deve ser um número inteiro entre 1 e 60.")
    Integer installments,

    @Size(max = 60, message = "O número do documento deve ter no máximo 60 caracteres.")
    String documentNumber,

    @Size(max = 500, message = "A observação deve ter no máximo 500 caracteres.")
    String notes) {

    public ContaPagarRequest {
        amount = Dinheiro.valor(amount);
        dueDate = Datas.dia(dueDate);
        competenceDate = Datas.dia(competenceDate);
        installments = Objects.requireNonNullElse(installments, 1);
    }
}
