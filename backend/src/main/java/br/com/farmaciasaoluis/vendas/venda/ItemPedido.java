package br.com.farmaciasaoluis.vendas.venda;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.vendas.venda.dto.VendaRequest;

/** Um produto pedido no carrinho: a quantidade somada, o desconto e o que a tela esperava encontrar (campanha e preço). */
record ItemPedido(String produtoId, long quantidade, BigDecimal desconto, String campanhaEsperada, BigDecimal precoEsperado) {

    /** O mesmo produto em várias linhas soma a quantidade, mas precisa vir com o mesmo desconto, campanha e preço. */
    static Map<String, ItemPedido> juntarPorProduto(List<VendaRequest.Item> itens) {
        Map<String, ItemPedido> pedidos = new LinkedHashMap<>();
        for (VendaRequest.Item item : itens) {
            ItemPedido novo = new ItemPedido(item.productId(), item.quantity(), item.discountPercent(), item.campaignId(), item.expectedSalePrice());
            pedidos.merge(item.productId(), novo, ItemPedido::somar);
        }
        return pedidos;
    }

    private ItemPedido somar(ItemPedido outro) {
        if (!mesmoValor(desconto, outro.desconto) || !Objects.equals(campanhaEsperada, outro.campanhaEsperada)
            || !mesmoValor(precoEsperado, outro.precoEsperado)) {
            throw new ApiException("O mesmo produto não pode aparecer com campanhas ou descontos diferentes na mesma venda.");
        }
        return new ItemPedido(produtoId, quantidade + outro.quantidade, desconto, campanhaEsperada, precoEsperado);
    }

    /** Compara pelo valor: 10 e 10,00 são iguais. */
    private static boolean mesmoValor(BigDecimal a, BigDecimal b) {
        return a == null || b == null ? a == b : a.compareTo(b) == 0;
    }
}
