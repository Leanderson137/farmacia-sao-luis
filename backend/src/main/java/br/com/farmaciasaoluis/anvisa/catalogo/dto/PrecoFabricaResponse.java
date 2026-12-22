package br.com.farmaciasaoluis.anvisa.catalogo.dto;

import java.math.BigDecimal;

import org.jspecify.annotations.Nullable;

/** Preço Fábrica (CMED) de um produto da farmácia e a alíquota de ICMS da lista. */
public record PrecoFabricaResponse(BigDecimal pf, @Nullable BigDecimal icmsRate) {
}
