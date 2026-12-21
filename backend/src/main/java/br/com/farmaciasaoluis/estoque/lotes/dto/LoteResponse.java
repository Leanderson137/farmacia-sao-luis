package br.com.farmaciasaoluis.estoque.lotes.dto;

/** O lote depois da correção. */
public record LoteResponse(String id, String lotNumber, String manufactureDate, String expirationDate, Double unitCost) {
}
