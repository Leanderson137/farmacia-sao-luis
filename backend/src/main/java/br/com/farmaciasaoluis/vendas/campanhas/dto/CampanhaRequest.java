package br.com.farmaciasaoluis.vendas.campanhas.dto;

import java.math.BigDecimal;
import java.time.Instant;

import br.com.farmaciasaoluis.comum.validacao.Formatos;
import br.com.farmaciasaoluis.comum.validacao.Valor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Campanha: desconto em % para um produto OU uma categoria, de startsAt até endsAt (data e hora com fuso,
 * "2026-12-01T03:00:00.000Z"). Que só um dos dois foi escolhido e que o início vem antes do fim é conferido em CampanhaService.
 */
public record CampanhaRequest(
    @NotBlank(message = "Informe um nome de campanha com até 120 caracteres.")
    @Size(max = 120, message = "Informe um nome de campanha com até 120 caracteres.")
    String name,

    @NotNull(message = "O desconto da campanha deve ser maior que 0% e no máximo 100%.")
    @Valor(min = 0.01, max = 100, message = "O desconto da campanha deve ser maior que 0% e no máximo 100%.")
    BigDecimal discountPercent,

    @Pattern(regexp = Formatos.UUID, message = "O produto é inválido.")
    String productId,

    @Pattern(regexp = Formatos.UUID, message = "A categoria é inválida.")
    String categoryId,

    @NotNull(message = "Informe um período válido: o início deve ser antes do fim.")
    Instant startsAt,

    @NotNull(message = "Informe um período válido: o início deve ser antes do fim.")
    Instant endsAt,

    Boolean active) {
}
