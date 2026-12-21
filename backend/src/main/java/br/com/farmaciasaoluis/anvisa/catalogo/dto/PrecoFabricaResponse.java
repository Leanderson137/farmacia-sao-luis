package br.com.farmaciasaoluis.anvisa.catalogo.dto;

/** Preço Fábrica (CMED) de um produto da farmácia e a alíquota de ICMS da lista. */
public record PrecoFabricaResponse(Double pf, Double icmsRate) {
}
