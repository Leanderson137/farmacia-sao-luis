package br.com.farmaciasaoluis.anvisa.catalogo.dto;

/** Resumo do "cadastrar todos". */
public record CadastroEmMassaResponse(
    Integer created,
    Long createdActive,
    Integer updatedPrices,
    Integer skippedDuplicatedBarcode,
    Integer withoutPrice,
    Integer minimumStock,
    Integer alertDaysBeforeExpiry) {
}
