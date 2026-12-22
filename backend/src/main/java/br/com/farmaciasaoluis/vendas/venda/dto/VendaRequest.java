package br.com.farmaciasaoluis.vendas.venda.dto;

import java.math.BigDecimal;
import java.util.List;

import org.hibernate.validator.constraints.Range;

import br.com.farmaciasaoluis.comum.validacao.Formatos;
import br.com.farmaciasaoluis.comum.validacao.UmDe;
import br.com.farmaciasaoluis.comum.validacao.Valor;
import br.com.farmaciasaoluis.controlados.dto.ReceitaRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Venda no caixa. Aqui ficam as regras de formato; as que dependem do banco (preço, campanha, estoque, receita)
 * são conferidas em VendaService.registrar.
 *
 * @param installments        parcelas no crédito (padrão 1)
 * @param saleDiscountPercent desconto na venda inteira (%), além dos descontos de cada produto
 * @param cashReceived        valor recebido em dinheiro (para o troco)
 * @param prescription        receita retida: só é conferida, e é obrigatória, quando a venda tem medicamento controlado
 */
public record VendaRequest(
    @NotEmpty(message = "Adicione produtos à venda antes de finalizar.")
    @Size(max = 100, message = "Uma venda pode ter no máximo 100 produtos.")
    List<@NotNull(message = "Confira os produtos e as quantidades da venda.") @Valid Item> items,

    @NotNull(message = "Selecione uma forma de pagamento válida.")
    @UmDe(value = {"dinheiro", "pix", "debito", "credito"}, message = "Selecione uma forma de pagamento válida.")
    String paymentMethod,

    @Range(min = 1, max = 12, message = "O número de parcelas deve ser um número inteiro entre 1 e 12.")
    Integer installments,

    @Size(max = 30, message = "A bandeira deve ter no máximo 30 caracteres.")
    String cardBrand,

    @Size(max = 40, message = "O código de autorização deve ter no máximo 40 caracteres.")
    String authorizationCode,

    @Size(max = 40, message = "O NSU deve ter no máximo 40 caracteres.")
    String nsu,

    @Valor(max = 100, message = "O desconto da venda deve ficar entre 0% e 100%.")
    BigDecimal saleDiscountPercent,

    @Pattern(regexp = Formatos.UUID, message = "O cliente é inválido.")
    String customerId,

    @Valor(message = "O valor recebido é inválido.")
    BigDecimal cashReceived,

    Boolean prescriptionPresented,
    ReceitaRequest prescription) {

    /**
     * Um produto do carrinho. campaignId (null = sem campanha) e expectedSalePrice são o que a tela mostrou ao operador:
     * se a campanha ou o preço mudaram, a venda é recusada para ele conferir. Sem expectedSalePrice, o preço não é conferido.
     */
    public record Item(
        @NotNull(message = "Confira os produtos e as quantidades da venda.")
        @Pattern(regexp = Formatos.UUID, message = "O produto é inválido.")
        String productId,

        @NotNull(message = "Confira os produtos e as quantidades da venda.")
        @Range(min = 1, max = 1_000_000, message = "Confira os produtos e as quantidades da venda.")
        Integer quantity,

        @Valor(max = 100, message = "O desconto de cada produto deve ficar entre 0% e 100%.")
        BigDecimal discountPercent,

        String campaignId,
        BigDecimal expectedSalePrice) {

        public Item {
            if (discountPercent == null) discountPercent = BigDecimal.ZERO;
        }
    }

    public VendaRequest {
        if (saleDiscountPercent == null) saleDiscountPercent = BigDecimal.ZERO;
        if (installments == null) installments = 1;
    }
}
