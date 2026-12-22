package br.com.farmaciasaoluis.financeiro.contasreceber.dto;

import java.util.List;

import br.com.farmaciasaoluis.comum.validacao.DataValida;
import br.com.farmaciasaoluis.comum.validacao.Formatos;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Baixa em lote: recebe todas as contas escolhidas pelo saldo em aberto (ex.: repasse da maquininha). */
public record RecebimentoEmLoteRequest(
    @NotNull(message = "Escolha pelo menos uma conta a receber.")
    @Size(min = 1, max = 1000, message = "Escolha pelo menos uma conta a receber.")
    List<@NotNull(message = "Selecione a conta a receber.") @Pattern(regexp = Formatos.UUID, message = "A conta a receber é inválida.") String> ids,

    String accountId,

    @DataValida(campo = "A data do recebimento")
    String receivedAt) {
}
