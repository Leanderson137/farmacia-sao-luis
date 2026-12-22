package br.com.farmaciasaoluis.compras.notas.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.hibernate.validator.constraints.Range;

import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.comum.util.Dinheiro;
import br.com.farmaciasaoluis.comum.util.Textos;
import br.com.farmaciasaoluis.comum.validacao.DataValida;
import br.com.farmaciasaoluis.comum.validacao.Digitos;
import br.com.farmaciasaoluis.comum.validacao.Formatos;
import br.com.farmaciasaoluis.comum.validacao.Valor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Lançamento da nota de entrada. Frete, outras despesas e desconto vazios ficam 0.
 * Sem parcelas, gera uma única no prazo de pagamento do fornecedor.
 */
public record NotaEntradaRequest(
    @NotNull(message = "Selecione o fornecedor.")
    @Pattern(regexp = Formatos.UUID, message = "O fornecedor é inválido.")
    String supplierId,

    @Pattern(regexp = Formatos.UUID, message = "O pedido de compra é inválido.")
    String purchaseOrderId,

    @NotBlank(message = "Informe o número da nota fiscal.")
    @Size(max = 20, message = "O número da nota fiscal deve ter no máximo 20 caracteres.")
    String invoiceNumber,

    @Size(max = 5, message = "A série deve ter no máximo 5 caracteres.")
    String invoiceSeries,

    @Digitos(value = 44, message = "A chave de acesso deve ter 44 dígitos.")
    String invoiceKey,

    @NotNull(message = "Informe a data de emissão.")
    @DataValida(campo = "A data de emissão")
    String issueDate,

    @NotNull(message = "Informe o frete.")
    @Valor(message = "O frete deve estar entre 0 e 100.000.000.")
    BigDecimal freight,

    @NotNull(message = "Informe as outras despesas.")
    @Valor(message = "As outras despesas devem estar entre 0 e 100.000.000.")
    BigDecimal otherCosts,

    @NotNull(message = "Informe o desconto.")
    @Valor(message = "O desconto deve estar entre 0 e 100.000.000.")
    BigDecimal discount,

    @Size(max = 1000, message = "A observação deve ter no máximo 1000 caracteres.")
    String notes,

    @NotNull(message = "Adicione pelo menos um produto à nota.")
    @Size(min = 1, max = 500, message = "Adicione pelo menos um produto à nota.")
    List<@Valid Item> items,

    @Size(max = 24, message = "A nota pode ter no máximo 24 parcelas.")
    List<@Valid Parcela> installments) {

    public NotaEntradaRequest {
        invoiceKey = Textos.somenteNumeros(invoiceKey);
        issueDate = Datas.dia(issueDate);
        freight = Dinheiro.valor(Objects.requireNonNullElse(freight, BigDecimal.ZERO));
        otherCosts = Dinheiro.valor(Objects.requireNonNullElse(otherCosts, BigDecimal.ZERO));
        discount = Dinheiro.valor(Objects.requireNonNullElse(discount, BigDecimal.ZERO));
    }

    /** Um produto da nota, com o lote (o número fica em maiúsculas) e o custo da nota (até 4 casas). */
    public record Item(
        @DataValida(campo = "A data de fabricação")
        String manufactureDate,

        @NotNull(message = "Informe a validade do lote.")
        @DataValida(campo = "A validade do lote")
        String expirationDate,

        @NotNull(message = "Selecione o produto.")
        @Pattern(regexp = Formatos.UUID, message = "O produto é inválido.")
        String productId,

        @NotBlank(message = "Informe o número do lote.")
        @Size(max = 40, message = "O número do lote deve ter no máximo 40 caracteres.")
        String lotNumber,

        @NotNull(message = "Informe a quantidade.")
        @Range(min = 1, max = 1_000_000_000, message = "A quantidade deve ser um número inteiro entre 1 e 1.000.000.000.")
        Integer quantity,

        @NotNull(message = "Informe o custo unitário.")
        @Valor(message = "O custo unitário deve estar entre 0 e 100.000.000.")
        BigDecimal unitCost) {

        public Item {
            manufactureDate = Datas.dia(manufactureDate);
            expirationDate = Datas.dia(expirationDate);
            lotNumber = lotNumber == null ? null : lotNumber.toUpperCase(Locale.ROOT);
            unitCost = Dinheiro.custo(unitCost);
        }
    }

    /** Uma parcela a pagar. */
    public record Parcela(
        @NotNull(message = "Informe o vencimento da parcela.")
        @DataValida(campo = "O vencimento da parcela")
        String dueDate,

        @NotNull(message = "Informe o valor da parcela.")
        @Valor(min = 0.01, message = "O valor da parcela deve estar entre 0,01 e 100.000.000.")
        BigDecimal amount) {

        public Parcela {
            dueDate = Datas.dia(dueDate);
            amount = Dinheiro.valor(amount);
        }
    }
}
