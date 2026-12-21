package br.com.farmaciasaoluis.estoque.lotes.dto;

import br.com.farmaciasaoluis.comum.validacao.UmDe;
import jakarta.validation.constraints.Size;

/** Descarte do lote: o motivo (padrão: vencimento) e uma observação opcional. */
public record DescarteRequest(
    @UmDe(value = {"vencimento", "avaria", "furto", "recolhimento", "outro"}, message = "O motivo da perda é inválido.")
    String lossReason,

    @Size(max = 300, message = "A observação deve ter no máximo 300 caracteres.")
    String reason) {
}
