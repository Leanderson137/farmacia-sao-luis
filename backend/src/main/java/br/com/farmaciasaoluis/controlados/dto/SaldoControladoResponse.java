package br.com.farmaciasaoluis.controlados.dto;

/** Saldo atual de um lote de medicamento controlado. */
public record SaldoControladoResponse(
    String productId,
    String productName,
    String activeIngredient,
    String controlList,
    String anvisaRegistration,
    String lotNumber,
    String expirationDate,
    Integer quantity) {
}
