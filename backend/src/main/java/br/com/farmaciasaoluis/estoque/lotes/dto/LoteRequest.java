package br.com.farmaciasaoluis.estoque.lotes.dto;

import java.math.BigDecimal;

import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.comum.util.Dinheiro;
import br.com.farmaciasaoluis.comum.validacao.DataValida;
import br.com.farmaciasaoluis.comum.validacao.Valor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Correção dos dados do lote (número, datas e custo). O número do lote fica em maiúsculas; o custo, com 4 casas. */
public record LoteRequest(
    @NotBlank(message = "Informe o número do lote.")
    @Size(max = 40, message = "O número do lote deve ter no máximo 40 caracteres.")
    String lotNumber,

    @DataValida(campo = "A data de fabricação")
    String manufactureDate,

    @NotNull(message = "Informe a validade.")
    @DataValida(campo = "A validade")
    String expirationDate,

    @NotNull(message = "Informe o custo unitário.")
    @Valor(message = "O custo unitário deve estar entre 0 e 100.000.000.")
    BigDecimal unitCost) {

    public LoteRequest {
        lotNumber = lotNumber == null ? null : lotNumber.toUpperCase(java.util.Locale.ROOT);
        manufactureDate = Datas.dia(manufactureDate);
        expirationDate = Datas.dia(expirationDate);
        unitCost = Dinheiro.custo(unitCost);
    }
}
