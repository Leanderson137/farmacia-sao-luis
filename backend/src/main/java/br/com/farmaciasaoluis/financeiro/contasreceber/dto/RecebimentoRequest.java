package br.com.farmaciasaoluis.financeiro.contasreceber.dto;

import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.comum.util.Numeros;
import br.com.farmaciasaoluis.comum.validacao.DataValida;
import br.com.farmaciasaoluis.comum.validacao.Formatos;
import br.com.farmaciasaoluis.comum.validacao.Valor;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Recebimento (total ou parcial). Sem valor, recebe o saldo em aberto; sem data, hoje. */
public record RecebimentoRequest(
    @NotNull(message = "Selecione a conta de entrada.")
    @Pattern(regexp = Formatos.UUID, message = "A conta de entrada é inválido.")
    String accountId,

    @DataValida(campo = "A data do recebimento")
    String receivedAt,

    @Valor(min = 0.01, message = "O valor recebido deve estar entre 0.01 e 100000000.")
    Double amount) {

    public RecebimentoRequest {
        receivedAt = Datas.dia(receivedAt);
        amount = Numeros.centavos(amount);
    }
}
