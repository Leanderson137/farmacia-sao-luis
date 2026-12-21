package br.com.farmaciasaoluis.compras.notas.dto;

import java.util.List;

import br.com.farmaciasaoluis.financeiro.Financeiro;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** A nota, os produtos e as parcelas geradas em contas a pagar. */
public record NotaEntradaDetalheResponse(
    @JsonUnwrapped NotaEntradaResponse nota,
    List<NotaEntradaItemResponse> items,
    List<Financeiro.ParcelaDaNota> payables) {
}
