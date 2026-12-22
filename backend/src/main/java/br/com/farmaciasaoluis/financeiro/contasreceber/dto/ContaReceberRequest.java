package br.com.farmaciasaoluis.financeiro.contasreceber.dto;

import java.math.BigDecimal;

import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.comum.util.Dinheiro;
import br.com.farmaciasaoluis.comum.validacao.DataValida;
import br.com.farmaciasaoluis.comum.validacao.Formatos;
import br.com.farmaciasaoluis.comum.validacao.UmDe;
import br.com.farmaciasaoluis.comum.validacao.Valor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Conta a receber lançada à mão (sem taxa). Sem competência, vale o vencimento. */
public record ContaReceberRequest(
    @NotBlank(message = "Informe a descrição.")
    @Size(max = 200, message = "A descrição deve ter no máximo 200 caracteres.")
    String description,

    @NotNull(message = "Selecione a categoria (plano de contas).")
    @Pattern(regexp = Formatos.UUID, message = "A categoria (plano de contas) é inválida.")
    String chartAccountId,

    @NotNull(message = "Informe o valor.")
    @Valor(min = 0.01, message = "O valor deve estar entre 0,01 e 100.000.000.")
    BigDecimal amount,

    @NotNull(message = "Informe o vencimento.")
    @DataValida(campo = "O vencimento")
    String dueDate,

    @DataValida(campo = "A competência")
    String competenceDate,

    @Pattern(regexp = Formatos.UUID, message = "O cliente é inválido.")
    String customerId,

    @UmDe(value = {"pix", "debito", "credito", "boleto", "outro"}, message = "A forma é inválida.")
    String method,

    @Size(max = 500, message = "A observação deve ter no máximo 500 caracteres.")
    String notes) {

    public ContaReceberRequest {
        amount = Dinheiro.valor(amount);
        dueDate = Datas.dia(dueDate);
        competenceDate = Datas.dia(competenceDate);
    }
}
