package br.com.farmaciasaoluis.vendas.venda;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.vendas.venda.CalculoDaVenda.Parte;
import br.com.farmaciasaoluis.vendas.venda.dto.VendaRequest;

/** As contas da venda, sem banco: descontos na ordem certa e nenhum centavo sobrando ou faltando. */
class CalculoDaVendaTest {

    private static Parte parte(String produto, long quantidade, long preco, long precoNaCampanha) {
        return new Parte(produto, "lote", quantidade, preco, precoNaCampanha, new BigDecimal("2.5000"), null, null);
    }

    @Test
    void semDescontoOTotalEASomaDosItens() {
        CalculoDaVenda calculo = CalculoDaVenda.de(List.of(parte("a", 2, 1250, 1250), parte("b", 1, 399, 399)), Map.of(), BigDecimal.ZERO);
        assertThat(calculo.subtotal()).isEqualTo(2899);
        assertThat(calculo.total()).isEqualTo(2899);
        assertThat(calculo.custoTotal()).isEqualByComparingTo("7.50");
    }

    @Test
    void itemDeGracaNaoFicaNegativoQuandoAVendaTambemTemDesconto() {
        List<Parte> partes = List.of(parte("a", 1, 333, 333), parte("b", 1, 334, 334), parte("gratis", 1, 7290, 7290));
        CalculoDaVenda calculo = CalculoDaVenda.de(partes, Map.of("gratis", new BigDecimal("100")), new BigDecimal("3.7"));
        assertThat(partes).allSatisfy(parte -> assertThat(parte.liquido()).isNotNegative());
        assertThat(partes.get(2).descontoDaVenda()).isZero();
        assertThat(calculo.total()).isEqualTo(667 - 25);
    }

    @Test
    void osCentavosQueSobramDoRateioFicamNaUltimaParte() {
        // 10% de R$ 10,00 = R$ 1,00, dividido em três partes de R$ 3,33, R$ 3,33 e R$ 3,34.
        List<Parte> partes = List.of(parte("a", 1, 333, 333), parte("b", 1, 333, 333), parte("c", 1, 334, 334));
        CalculoDaVenda calculo = CalculoDaVenda.de(partes, Map.of(), BigDecimal.TEN);
        assertThat(partes).extracting(Parte::descontoDaVenda).containsExactly(33L, 33L, 34L);
        assertThat(calculo.total()).isEqualTo(900);
        assertThat(partes.stream().mapToLong(Parte::liquido).sum()).isEqualTo(calculo.total());
    }

    @Test
    void campanhaDescontoDoItemEDescontoDaVendaSeAplicamNestaOrdem() {
        // R$ 20,00 com campanha de 10% = 18,00; item com 10% = 16,20; venda com 5% = 15,39.
        CalculoDaVenda calculo = CalculoDaVenda.de(List.of(parte("a", 2, 1000, 900)), Map.of("a", BigDecimal.TEN), new BigDecimal("5"));
        assertThat(calculo.descontoDasCampanhas()).isEqualTo(200);
        assertThat(calculo.descontoDosItens()).isEqualTo(180);
        assertThat(calculo.descontoDaVenda()).isEqualTo(81);
        assertThat(calculo.total()).isEqualTo(1539);
    }

    @Test
    void descontoDeCemPorCentoZeraAVendaSemErro() {
        CalculoDaVenda calculo = CalculoDaVenda.de(List.of(parte("a", 3, 333, 333)), Map.of("a", new BigDecimal("100")), BigDecimal.TEN);
        assertThat(calculo.total()).isZero();
        assertThat(calculo.descontoDaVenda()).isZero();
    }

    @Test
    void oMesmoProdutoEmDuasLinhasSomaSeVierComOsMesmosValores() {
        VendaRequest.Item um = new VendaRequest.Item("a", 1, BigDecimal.ZERO, null, new BigDecimal("10.0"));
        VendaRequest.Item outro = new VendaRequest.Item("a", 2, new BigDecimal("0.00"), null, new BigDecimal("10.00"));
        assertThat(ItemPedido.juntarPorProduto(List.of(um, outro)).get("a").quantidade()).isEqualTo(3);
        VendaRequest.Item comDesconto = new VendaRequest.Item("a", 1, BigDecimal.TEN, null, new BigDecimal("10.00"));
        assertThatThrownBy(() -> ItemPedido.juntarPorProduto(List.of(um, comDesconto))).isInstanceOf(ApiException.class);
    }
}
