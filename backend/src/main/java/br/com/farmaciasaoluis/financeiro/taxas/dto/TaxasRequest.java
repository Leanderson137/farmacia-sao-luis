package br.com.farmaciasaoluis.financeiro.taxas.dto;

import java.math.BigDecimal;
import java.util.List;

import org.hibernate.validator.constraints.Range;

import br.com.farmaciasaoluis.comum.util.Dinheiro;
import br.com.farmaciasaoluis.comum.validacao.UmDe;
import br.com.farmaciasaoluis.comum.validacao.Valor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** As taxas das formas de pagamento (de 1 a 4). */
public record TaxasRequest(
    @NotNull(message = "Informe a taxa de pelo menos uma forma de pagamento.")
    @Size(min = 1, max = 4, message = "Informe a taxa de pelo menos uma forma de pagamento.")
    List<@Valid Taxa> settings) {

    public record Taxa(
        @NotNull(message = "Selecione a forma de pagamento.")
        @UmDe(value = {"dinheiro", "pix", "debito", "credito"}, message = "A forma de pagamento é inválida.")
        String method,

        @NotNull(message = "Informe a taxa (%).")
        @Valor(max = 99.99, message = "A taxa (%) deve estar entre 0 e 99,99.")
        BigDecimal feePercent,

        @NotNull(message = "Informe o prazo de recebimento.")
        @Range(min = 0, max = 365, message = "O prazo de recebimento deve ser um número inteiro entre 0 e 365.")
        Integer settlementDays) {

        public Taxa {
            feePercent = Dinheiro.valor(feePercent);
        }
    }
}
