package br.com.farmaciasaoluis.vendas.venda.dto;

import java.util.List;

import org.hibernate.validator.constraints.Range;

import br.com.farmaciasaoluis.config.SoNumero;
import br.com.farmaciasaoluis.controlados.dto.ReceitaRequest;
import jakarta.validation.constraints.NotNull;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.annotation.JsonDeserialize;

/**
 * Venda no caixa. As regras (quantidades, descontos, forma de pagamento, receita) são conferidas na venda,
 * na ordem em que o caixa mostra os erros: ver VendaService.registrar. (As anotações de installments só dão
 * a mensagem quando o valor nem é um número.)
 *
 * @param saleDiscountPercent desconto na venda inteira (%), além dos descontos de cada produto
 * @param cashReceived        valor recebido em dinheiro (para o troco)
 * @param prescription        receita retida, obrigatória quando a venda tem medicamento controlado
 */
public record VendaRequest(
    List<Item> items,
    String paymentMethod,

    @NotNull(message = "Informe o número de parcelas.")
    @Range(min = 1, max = 12, message = "O número de parcelas deve ser um número inteiro entre 1 e 12.")
    Integer installments,

    String cardBrand,
    String authorizationCode,
    String nsu,
    @JsonDeserialize(using = SoNumero.class) Double saleDiscountPercent,
    String customerId,
    Double cashReceived,
    Boolean prescriptionPresented,
    ReceitaRequest prescription) {

    /**
     * Um produto do carrinho. campaignId e expectedSalePrice são o que a tela mostrou ao operador:
     * se a campanha ou o preço mudaram, a venda é recusada para ele conferir. Ausentes (null) não são conferidos;
     * campaignId enviado como null quer dizer "sem campanha".
     */
    public record Item(
        String productId,
        @JsonDeserialize(using = SoNumero.class) Double quantity,
        @JsonDeserialize(using = SoNumero.class) Double discountPercent,
        JsonNode campaignId,
        JsonNode expectedSalePrice) {
    }
}
