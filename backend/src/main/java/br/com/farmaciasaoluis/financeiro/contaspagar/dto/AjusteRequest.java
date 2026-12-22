package br.com.farmaciasaoluis.financeiro.contaspagar.dto;

import java.math.BigDecimal;

import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.comum.util.Dinheiro;
import br.com.farmaciasaoluis.comum.validacao.DataValida;
import br.com.farmaciasaoluis.comum.validacao.Valor;
import jakarta.validation.constraints.NotNull;

/** Confirma o valor de uma conta (ex.: a fatura de luz chegou) e, se quiser, muda o vencimento. */
public record AjusteRequest(
    @NotNull(message = "Informe o valor.")
    @Valor(min = 0.01, message = "O valor deve estar entre 0,01 e 100.000.000.")
    BigDecimal amount,

    @DataValida(campo = "O vencimento")
    String dueDate) {

    public AjusteRequest {
        amount = Dinheiro.valor(amount);
        dueDate = Datas.dia(dueDate);
    }
}
