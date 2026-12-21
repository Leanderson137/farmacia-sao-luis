package br.com.farmaciasaoluis.vendas.campanhas.dto;

/**
 * Campanha: desconto em % para um produto OU uma categoria, de startsAt até endsAt
 * (data "2026-12-01" ou data e hora). As regras são conferidas em CampanhaService.
 */
public record CampanhaRequest(String name, Double discountPercent, String productId, String categoryId, String startsAt, String endsAt,
                              Boolean active) {
}
