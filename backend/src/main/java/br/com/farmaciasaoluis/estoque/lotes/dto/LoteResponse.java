package br.com.farmaciasaoluis.estoque.lotes.dto;

import java.math.BigDecimal;

import org.jspecify.annotations.Nullable;

/** O lote depois da correção. */
public record LoteResponse(String id, String lotNumber, @Nullable String manufactureDate, String expirationDate, BigDecimal unitCost) {
}
