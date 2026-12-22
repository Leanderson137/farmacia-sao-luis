package br.com.farmaciasaoluis.vendas.devolucoes.dto;

import java.util.List;

import org.hibernate.validator.constraints.Range;

import br.com.farmaciasaoluis.comum.validacao.UmDe;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Cancelamento (kind = cancellation, a venda inteira; restockAll = false deixa tudo como perda)
 * ou devolução (kind = return, só os itens informados). Os itens são conferidos com a venda em DevolucaoService.
 */
public record DevolucaoRequest(
    @NotNull(message = "Selecione o tipo de estorno.")
    @UmDe(value = {"cancellation", "return"}, message = "O tipo de estorno é inválido.")
    String kind,

    @NotBlank(message = "Informe o motivo.")
    @Size(max = 300, message = "O motivo deve ter no máximo 300 caracteres.")
    String reason,

    @NotNull(message = "Selecione a forma de reembolso.")
    @UmDe(value = {"dinheiro", "pix", "estorno_cartao"}, message = "A forma de reembolso é inválida.")
    String refundMethod,

    Boolean restockAll,

    List<Item> items) {

    /** Um item da venda a devolver. restock = volta para o estoque (lote vencido ou descartado nunca volta). */
    public record Item(
        String saleItemId,

        @NotNull(message = "Informe a quantidade devolvida.")
        @Range(min = 1, max = 1_000_000_000, message = "A quantidade devolvida deve ser um número inteiro entre 1 e 1.000.000.000.")
        Integer quantity,

        Boolean restock) {
    }
}
