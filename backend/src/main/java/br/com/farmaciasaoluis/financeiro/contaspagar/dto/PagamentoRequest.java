package br.com.farmaciasaoluis.financeiro.contaspagar.dto;

import java.math.BigDecimal;

import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.comum.util.Dinheiro;
import br.com.farmaciasaoluis.comum.validacao.DataValida;
import br.com.farmaciasaoluis.comum.validacao.Formatos;
import br.com.farmaciasaoluis.comum.validacao.Valor;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Pagamento (total ou parcial) de uma conta. Sem valor, paga o saldo em aberto; sem data, hoje. */
public record PagamentoRequest(
    @NotNull(message = "Selecione a conta de saída.")
    @Pattern(regexp = Formatos.UUID, message = "A conta de saída é inválida.")
    String accountId,

    @DataValida(campo = "A data do pagamento")
    String paidAt,

    @Valor(min = 0.01, message = "O valor pago deve estar entre 0,01 e 100.000.000.")
    BigDecimal amount) {

    public PagamentoRequest {
        paidAt = Datas.dia(paidAt);
        amount = Dinheiro.valor(amount);
    }
}
