package br.com.farmaciasaoluis.financeiro.gastosfixos.dto;

import java.math.BigDecimal;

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
 * Gasto fixo mensal. Sem mês de início, começa no mês atual. Valor variável (luz, água): as contas nascem
 * "estimadas" e o valor é confirmado quando a fatura chega.
 */
public record GastoFixoRequest(
    @DataValida(campo = "O mês de início")
    String startsOn,

    @NotBlank(message = "Informe a descrição.")
    @Size(max = 160, message = "A descrição deve ter no máximo 160 caracteres.")
    String description,

    @NotNull(message = "Selecione a categoria.")
    @Pattern(regexp = Formatos.UUID, message = "A categoria é inválida.")
    String chartAccountId,

    @Pattern(regexp = Formatos.UUID, message = "O fornecedor é inválido.")
    String supplierId,

    @NotNull(message = "Informe o valor mensal.")
    @Valor(min = 0.01, message = "O valor mensal deve estar entre 0,01 e 100.000.000.")
    BigDecimal amount,

    @NotNull(message = "Informe o dia do vencimento.")
    @Range(min = 1, max = 31, message = "O dia do vencimento deve ser um número inteiro entre 1 e 31.")
    Integer dueDay,

    Boolean variableAmount,

    @DataValida(campo = "O mês de término")
    String endsOn,

    @Size(max = 500, message = "A observação deve ter no máximo 500 caracteres.")
    String notes) {

    public GastoFixoRequest {
        startsOn = Datas.dia(startsOn);
        endsOn = Datas.dia(endsOn);
        amount = Dinheiro.valor(amount);
        variableAmount = Boolean.TRUE.equals(variableAmount);
    }
}
