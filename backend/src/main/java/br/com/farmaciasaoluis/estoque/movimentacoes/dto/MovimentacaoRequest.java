package br.com.farmaciasaoluis.estoque.movimentacoes.dto;

import org.hibernate.validator.constraints.Range;

import br.com.farmaciasaoluis.comum.validacao.Formatos;
import br.com.farmaciasaoluis.comum.validacao.UmDe;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Movimentação manual pelo painel.
 * loss (perda): baixa quantity, com o motivo obrigatório. adjustment (ajuste): define o saldo do lote como newQuantity,
 * com a observação obrigatória.
 */
public record MovimentacaoRequest(
    @NotNull(message = "Selecione o lote.")
    @Pattern(regexp = Formatos.UUID, message = "O lote é inválido.")
    String lotId,

    @NotNull(message = "Selecione o tipo de movimentação.")
    @UmDe(value = {"loss", "adjustment"}, message = "O tipo de movimentação é inválido.")
    String type,

    @Size(max = 300, message = "A observação deve ter no máximo 300 caracteres.")
    String reason,

    @Range(min = 0, max = 1_000_000_000, message = "A nova quantidade deve ser um número inteiro entre 0 e 1.000.000.000.")
    Integer newQuantity,

    @Range(min = 1, max = 1_000_000_000, message = "A quantidade deve ser um número inteiro entre 1 e 1.000.000.000.")
    Integer quantity,

    @UmDe(value = {"vencimento", "avaria", "furto", "recolhimento", "outro"}, message = "O motivo da perda é inválido.")
    String lossReason) {
}
