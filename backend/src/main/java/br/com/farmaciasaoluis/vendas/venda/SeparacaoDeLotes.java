package br.com.farmaciasaoluis.vendas.venda;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Component;

import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.erro.ConflitoException;
import br.com.farmaciasaoluis.comum.erro.NaoEncontradoException;
import br.com.farmaciasaoluis.comum.util.Dinheiro;
import br.com.farmaciasaoluis.estoque.Estoque;
import br.com.farmaciasaoluis.produtos.Produtos;
import br.com.farmaciasaoluis.vendas.campanhas.CampanhaService;

/**
 * Escolhe de quais lotes sai cada produto da venda: o que vence antes sai primeiro (FEFO). Confere antes se o produto
 * pode ser vendido e se o preço e a campanha ainda são os que a tela mostrou.
 */
@Component
class SeparacaoDeLotes {

    /** O que vai sair do estoque e os produtos que pedem receita (retida na farmácia ou só apresentada). */
    record Separados(List<CalculoDaVenda.Parte> partes, List<String> retemReceita, List<String> apresentaReceita) {
    }

    private final Produtos produtos;
    private final CampanhaService campanhas;
    private final Estoque estoque;

    SeparacaoDeLotes(Produtos produtos, CampanhaService campanhas, Estoque estoque) {
        this.produtos = produtos;
        this.campanhas = campanhas;
        this.estoque = estoque;
    }

    /** Trava os produtos e os lotes até o fim da venda, sempre na mesma ordem, para duas vendas não se travarem. */
    Separados separar(Map<String, ItemPedido> pedidos) {
        Separados separados = new Separados(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        pedidos.values().stream().sorted(Comparator.comparing(ItemPedido::produtoId)).forEach(pedido -> {
            Produtos.ProdutoParaVenda produto = produtos.travarParaVenda(pedido.produtoId())
                .orElseThrow(() -> new NaoEncontradoException("Um dos produtos da venda não foi encontrado."));
            if (!produto.ativo()) throw new ApiException(produto.nome() + " está desativado e não pode ser vendido.");
            if (produto.retemReceita() || produto.listaDeControle() != null) separados.retemReceita().add(produto.nome());
            else if (produto.exigeReceita()) separados.apresentaReceita().add(produto.nome());
            separados.partes().addAll(separarProduto(pedido, produto));
        });
        return separados;
    }

    private List<CalculoDaVenda.Parte> separarProduto(ItemPedido pedido, Produtos.ProdutoParaVenda produto) {
        long preco = conferirPreco(pedido, produto);
        CampanhaService.CampanhaAtiva campanha = conferirCampanha(pedido, produto);
        long precoNaCampanha = campanha == null ? preco
            : Dinheiro.percentual(preco, BigDecimal.valueOf(100).subtract(campanha.descontoPercentual()));
        List<CalculoDaVenda.Parte> partes = new ArrayList<>();
        long falta = pedido.quantidade();
        for (Estoque.LoteParaVenda lote : estoque.lotesParaVenda(pedido.produtoId())) {
            if (falta == 0) break;
            long quantidade = Math.min(falta, lote.quantidade());
            partes.add(new CalculoDaVenda.Parte(pedido.produtoId(), lote.id(), quantidade, preco, precoNaCampanha, lote.custoUnitario(),
                campanha == null ? null : campanha.id(), campanha == null ? null : campanha.nome()));
            falta -= quantidade;
        }
        if (falta > 0) throw new ApiException("Estoque válido insuficiente para " + produto.nome() + ".");
        return partes;
    }

    private static long conferirPreco(ItemPedido pedido, Produtos.ProdutoParaVenda produto) {
        long preco = Dinheiro.centavos(produto.precoDeVenda());
        if (preco <= 0) throw new ApiException("Cadastre o preço de venda de " + produto.nome() + " antes de vendê-lo.");
        if (pedido.precoEsperado() != null && Dinheiro.centavos(pedido.precoEsperado()) != preco) {
            throw new ConflitoException("O preço de " + produto.nome() + " mudou. Confira o carrinho antes de finalizar novamente.");
        }
        return preco;
    }

    private CampanhaService.CampanhaAtiva conferirCampanha(ItemPedido pedido, Produtos.ProdutoParaVenda produto) {
        CampanhaService.CampanhaAtiva campanha = campanhas.melhorPara(pedido.produtoId(), produto.categoriaId()).orElse(null);
        if (!Objects.equals(pedido.campanhaEsperada(), campanha == null ? null : campanha.id())) {
            throw new ConflitoException("As campanhas promocionais mudaram. Confira os valores antes de finalizar novamente.");
        }
        return campanha;
    }
}
