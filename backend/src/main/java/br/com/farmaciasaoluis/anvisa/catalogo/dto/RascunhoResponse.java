package br.com.farmaciasaoluis.anvisa.catalogo.dto;

import java.math.BigDecimal;

import org.jspecify.annotations.Nullable;

/** Campos do formulário de produto já preenchidos a partir da tabela (a tela abre o cadastro com eles). */
public record RascunhoResponse(
    String name,
    @Nullable String activeIngredient,
    @Nullable String concentration,
    @Nullable String presentation,
    @Nullable String manufacturer,
    @Nullable String barcode,
    @Nullable BigDecimal pmc,
    @Nullable String anvisaRegistration,
    @Nullable String drugType,
    @Nullable String tarja,
    @Nullable String controlList,
    Boolean requiresPrescription,
    Boolean retainsPrescription) {
}
