package br.com.farmaciasaoluis.anvisa.catalogo.dto;

/** Campos do formulário de produto já preenchidos a partir da tabela (a tela abre o cadastro com eles). */
public record RascunhoResponse(
    String name,
    String activeIngredient,
    String concentration,
    String presentation,
    String manufacturer,
    String barcode,
    Double pmc,
    String anvisaRegistration,
    String drugType,
    String tarja,
    String controlList,
    Boolean requiresPrescription,
    Boolean retainsPrescription) {
}
