package br.com.farmaciasaoluis.financeiro.contas.dto;

import java.math.BigDecimal;
import java.util.Objects;

import br.com.farmaciasaoluis.comum.util.Dinheiro;
import br.com.farmaciasaoluis.comum.validacao.UmDe;
import br.com.farmaciasaoluis.comum.validacao.Valor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Nova conta financeira. Saldo inicial vazio fica 0 (pode ser negativo). */
public record ContaFinanceiraRequest(
    @NotBlank(message = "Informe o nome da conta.")
    @Size(max = 80, message = "O nome da conta deve ter no máximo 80 caracteres.")
    String name,

    @NotNull(message = "Selecione o tipo da conta.")
    @UmDe(value = {"cash", "bank", "acquirer"}, message = "O tipo da conta é inválido.")
    String kind,

    @NotNull(message = "Informe o saldo inicial.")
    @Valor(min = -100_000_000, message = "O saldo inicial deve estar entre -100.000.000 e 100.000.000.")
    BigDecimal openingBalance) {

    public ContaFinanceiraRequest {
        openingBalance = Dinheiro.valor(Objects.requireNonNullElse(openingBalance, BigDecimal.ZERO));
    }
}
