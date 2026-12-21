package br.com.farmaciasaoluis.financeiro.contas.dto;

/** A conta recém-criada. */
public record ContaFinanceiraCriadaResponse(String id, String name, String kind, Double openingBalance) {
}
