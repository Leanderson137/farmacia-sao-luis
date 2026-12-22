package br.com.farmaciasaoluis.financeiro.contas.dto;

import java.math.BigDecimal;

/** A conta recém-criada. */
public record ContaFinanceiraCriadaResponse(String id, String name, String kind, BigDecimal openingBalance) {
}
