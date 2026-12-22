package br.com.farmaciasaoluis.financeiro.lancamentos.dto;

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

/**
 * Lançamento avulso já realizado (in = entrada, out = saída, com a categoria) ou transferência entre contas
 * (transfer, com a conta de destino). Sem data, vale hoje.
 */
public record LancamentoRequest(
    @NotNull(message = "Selecione o tipo de lançamento.")
    @UmDe(value = {"in", "out", "transfer"}, message = "O tipo de lançamento é inválido.")
    String kind,

    @NotNull(message = "Informe o valor.")
    @Valor(min = 0.01, message = "O valor deve estar entre 0,01 e 100.000.000.")
    BigDecimal amount,

    @DataValida(campo = "A data")
    String occurredAt,

    @NotBlank(message = "Informe a descrição.")
    @Size(max = 200, message = "A descrição deve ter no máximo 200 caracteres.")
    String description,

    @NotNull(message = "Selecione a conta.")
    @Pattern(regexp = Formatos.UUID, message = "A conta é inválida.")
    String accountId,

    @Pattern(regexp = Formatos.UUID, message = "A conta de destino é inválida.")
    String targetAccountId,

    @Pattern(regexp = Formatos.UUID, message = "A categoria (plano de contas) é inválida.")
    String chartAccountId) {

    public LancamentoRequest {
        amount = Dinheiro.valor(amount);
        occurredAt = Datas.dia(occurredAt);
    }
}
