package br.com.farmaciasaoluis.compras.pedidos.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

import org.hibernate.validator.constraints.Range;

import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.comum.util.Dinheiro;
import br.com.farmaciasaoluis.comum.validacao.DataValida;
import br.com.farmaciasaoluis.comum.validacao.Formatos;
import br.com.farmaciasaoluis.comum.validacao.Valor;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Pedido de compra (criar ou editar o rascunho). Cada produto aparece uma vez; custo vazio fica 0. */
public record PedidoCompraRequest(
    @NotNull(message = "Selecione o fornecedor.")
    @Pattern(regexp = Formatos.UUID, message = "O fornecedor é inválido.")
    String supplierId,

    @NotNull(message = "Adicione pelo menos um produto ao pedido.")
    @Size(min = 1, max = 300, message = "Adicione pelo menos um produto ao pedido.")
    List<@Valid Item> items,

    @DataValida(campo = "A previsão de entrega")
    String expectedDate,

    @Size(max = 1000, message = "A observação deve ter no máximo 1000 caracteres.")
    String notes) {

    public PedidoCompraRequest {
        expectedDate = Datas.dia(expectedDate);
    }

    /** Um produto do pedido. O custo tem até 4 casas. */
    public record Item(
        @NotNull(message = "Selecione o produto.")
        @Pattern(regexp = Formatos.UUID, message = "O produto é inválido.")
        String productId,

        @NotNull(message = "Informe a quantidade.")
        @Range(min = 1, max = 1_000_000_000, message = "A quantidade deve ser um número inteiro entre 1 e 1.000.000.000.")
        Integer quantity,

        @NotNull(message = "Informe o custo unitário.")
        @Valor(message = "O custo unitário deve estar entre 0 e 100.000.000.")
        BigDecimal unitCost) {

        public Item {
            unitCost = Dinheiro.custo(Objects.requireNonNullElse(unitCost, BigDecimal.ZERO));
        }
    }
}
