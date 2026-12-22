package br.com.farmaciasaoluis.vendas.venda;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.ObjLongConsumer;
import java.util.function.ToLongFunction;
import java.util.stream.LongStream;

import br.com.farmaciasaoluis.comum.util.Dinheiro;

/**
 * As contas da venda, em centavos inteiros: soma os itens e rateia os descontos entre os lotes de onde eles saíram.
 * Só faz conta (não usa banco nem outros módulos). A ordem é: campanha, desconto do item e desconto da venda.
 */
final class CalculoDaVenda {

    /** Parte de um produto que sai de um lote, com o preço, o custo e os descontos que couberam a ela (em centavos). */
    static final class Parte {
        final String produtoId;
        final String loteId;
        final long quantidade;
        final long preco;
        final BigDecimal custo;
        final String campanhaId;
        final String campanhaNome;
        final long descontoDaCampanha;
        private long descontoDoItem;
        private long descontoDaVenda;

        /** precoNaCampanha: o preço da unidade já com a campanha (igual ao preço quando não há campanha). */
        Parte(String produtoId, String loteId, long quantidade, long preco, long precoNaCampanha, BigDecimal custo,
              String campanhaId, String campanhaNome) {
            this.produtoId = produtoId;
            this.loteId = loteId;
            this.quantidade = quantidade;
            this.preco = preco;
            this.custo = custo;
            this.campanhaId = campanhaId;
            this.campanhaNome = campanhaNome;
            this.descontoDaCampanha = (preco - precoNaCampanha) * quantidade;
        }

        long bruto() {
            return preco * quantidade;
        }

        long descontoDoItem() {
            return descontoDoItem;
        }

        long descontoDaVenda() {
            return descontoDaVenda;
        }

        /** O que falta pagar por esta parte depois dos descontos já aplicados. */
        long liquido() {
            return bruto() - descontoDaCampanha - descontoDoItem - descontoDaVenda;
        }
    }

    private final List<Parte> partes;

    private CalculoDaVenda(List<Parte> partes) {
        this.partes = partes;
    }

    /** Aplica os descontos. descontoPorProduto e descontoNaVenda são percentuais. */
    static CalculoDaVenda de(List<Parte> partes, Map<String, BigDecimal> descontoPorProduto, BigDecimal descontoNaVenda) {
        descontoPorProduto.forEach((produtoId, percentual) ->
            descontar(partes.stream().filter(p -> p.produtoId.equals(produtoId)).toList(), percentual, (p, valor) -> p.descontoDoItem = valor));
        descontar(partes, descontoNaVenda, (p, valor) -> p.descontoDaVenda = valor);
        return new CalculoDaVenda(partes);
    }

    /**
     * Divide o desconto na proporção do valor de cada parte. Os centavos que sobram do arredondamento vão um a um para as
     * últimas partes que ainda têm valor: um item que já saiu de graça não pode ficar negativo.
     */
    private static void descontar(List<Parte> partes, BigDecimal percentual, ObjLongConsumer<Parte> aplicar) {
        long base = somar(partes, Parte::liquido);
        long desconto = Dinheiro.percentual(base, percentual);
        if (desconto == 0) return;
        long[] cotas = partes.stream().mapToLong(parte -> desconto * parte.liquido() / base).toArray();
        long resta = desconto - LongStream.of(cotas).sum();
        for (int i = partes.size() - 1; resta > 0; i = i == 0 ? partes.size() - 1 : i - 1) {
            if (cotas[i] < partes.get(i).liquido()) {
                cotas[i]++;
                resta--;
            }
        }
        for (int i = 0; i < cotas.length; i++) aplicar.accept(partes.get(i), cotas[i]);
    }

    List<Parte> partes() {
        return partes;
    }

    long subtotal() {
        return somar(partes, Parte::bruto);
    }

    long descontoDasCampanhas() {
        return somar(partes, p -> p.descontoDaCampanha);
    }

    long descontoDosItens() {
        return somar(partes, Parte::descontoDoItem);
    }

    long descontoDaVenda() {
        return somar(partes, Parte::descontoDaVenda);
    }

    long descontoTotal() {
        return descontoDasCampanhas() + descontoDosItens() + descontoDaVenda();
    }

    long total() {
        return subtotal() - descontoTotal();
    }

    /** Quanto a farmácia pagou pelo que está saindo (o custo é o de cada lote). */
    BigDecimal custoTotal() {
        return partes.stream().map(p -> Dinheiro.vezes(p.custo, p.quantidade)).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static long somar(List<Parte> partes, ToLongFunction<Parte> valor) {
        return partes.stream().mapToLong(valor).sum();
    }
}
