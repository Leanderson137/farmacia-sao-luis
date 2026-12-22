package br.com.farmaciasaoluis.controlados.dto;

import org.jspecify.annotations.Nullable;

/** Saldo atual de um lote de medicamento controlado. */
public record SaldoControladoResponse(
    String productId,
    String productName,
    @Nullable String activeIngredient,
    String controlList,
    @Nullable String anvisaRegistration,
    String lotNumber,
    String expirationDate,
    Integer quantity) {
}
