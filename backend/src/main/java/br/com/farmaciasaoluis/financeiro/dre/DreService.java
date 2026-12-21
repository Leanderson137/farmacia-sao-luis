package br.com.farmaciasaoluis.financeiro.dre;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.comum.util.Numeros;
import br.com.farmaciasaoluis.financeiro.dre.dto.DreFiltro;
import br.com.farmaciasaoluis.financeiro.dre.dto.DreResponse;

/**
 * DRE gerencial por competência.
 * <ul>
 *   <li>Receita bruta = preço cheio dos itens vendidos (vendas não canceladas)</li>
 *   <li>(-) Descontos concedidos, (-) Devoluções, (-) Impostos lançados em contas a pagar (grupo "deducoes")</li>
 *   <li>(-) CMV = custo dos lotes baixados nas vendas, menos o custo das devoluções que voltaram ao estoque</li>
 *   <li>(-) Perdas e ajustes de estoque (perdas, inventário, ajustes, devoluções sem retorno ao estoque)</li>
 *   <li>(-) Despesas por grupo (contas a pagar por competência + lançamentos avulsos), taxas de cartão</li>
 *   <li>(+) Outras receitas</li>
 * </ul>
 */
@Service
class DreService {

    private final DreRepository repository;

    DreService(DreRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    DreResponse calcular(DreFiltro filtro) {
        String hoje = Datas.hojeUtc();
        String inicio = filtro.start() != null ? Datas.dia(filtro.start()) : hoje.substring(0, 8) + "01";
        String fim = filtro.end() != null ? Datas.dia(filtro.end()) : hoje;
        if (inicio.compareTo(fim) > 0) throw new ApiException("A data inicial deve ser anterior à final.");

        DreRepository.Vendas vendas = repository.vendas(inicio, fim);
        DreRepository.Devolucoes devolucoes = repository.devolucoes(inicio, fim);
        double perdasDeEstoque = repository.perdasDeEstoque(inicio, fim);
        double taxasDeCartao = repository.taxasDeCartao(inicio, fim);
        List<DreResponse.Detalhe> porConta = repository.porContaDoPlano(inicio, fim);
        java.util.function.ToLongFunction<String> soma = grupo -> porConta.stream()
            .filter(d -> grupo.equals(d.dreGroup())).mapToLong(d -> Numeros.paraCentavos(d.amount())).sum();

        long receitaBruta = Numeros.paraCentavos(vendas.gross());
        long descontos = Numeros.paraCentavos(vendas.discounts());
        long devolvido = Numeros.paraCentavos(devolucoes.amount());
        long impostos = soma.applyAsLong("deducoes");
        long receitaLiquida = receitaBruta - descontos - devolvido - impostos;
        long cmv = (long) Numeros.arredondar((vendas.cost() - devolucoes.cost()) * 100);
        long lucroBruto = receitaLiquida - cmv;
        long perdas = (long) Numeros.arredondar((perdasDeEstoque + devolucoes.lostCost()) * 100);
        long pessoal = soma.applyAsLong("despesa_pessoal");
        long ocupacao = soma.applyAsLong("despesa_ocupacao");
        long administrativa = soma.applyAsLong("despesa_administrativa");
        long comercial = soma.applyAsLong("despesa_comercial");
        long financeira = soma.applyAsLong("despesa_financeira") + Numeros.paraCentavos(taxasDeCartao);
        long outras = soma.applyAsLong("outras_despesas");
        long outrasReceitas = soma.applyAsLong("receita_financeira") + soma.applyAsLong("outras_receitas");
        long despesas = pessoal + ocupacao + administrativa + comercial + financeira + outras;
        long resultado = lucroBruto - perdas - despesas + outrasReceitas;
        int quantidade = vendas.count();

        List<DreResponse.Linha> linhas = List.of(
            linha("receita_bruta", "Receita bruta de vendas", reais(receitaBruta), 0, false),
            linha("descontos", "(-) Descontos concedidos", -reais(descontos), 1, false),
            linha("devolucoes", "(-) Devoluções de vendas", -reais(devolvido), 1, false),
            linha("impostos", "(-) Impostos sobre vendas", -reais(impostos), 1, false),
            linha("receita_liquida", "= Receita líquida", reais(receitaLiquida), 0, true),
            linha("cmv", "(-) Custo das mercadorias vendidas (CMV)", -reais(cmv), 1, false),
            linha("lucro_bruto", "= Lucro bruto", reais(lucroBruto), 0, true),
            linha("perdas", "(-) Perdas e ajustes de estoque", -reais(perdas), 1, false),
            linha("despesa_pessoal", "(-) Despesas com pessoal", -reais(pessoal), 1, false),
            linha("despesa_ocupacao", "(-) Ocupação (aluguel, energia, água, internet)", -reais(ocupacao), 1, false),
            linha("despesa_administrativa", "(-) Despesas administrativas", -reais(administrativa), 1, false),
            linha("despesa_comercial", "(-) Despesas comerciais", -reais(comercial), 1, false),
            linha("despesa_financeira", "(-) Despesas financeiras (inclui taxas de cartão)", -reais(financeira), 1, false),
            linha("outras_despesas", "(-) Outras despesas", -reais(outras), 1, false),
            linha("outras_receitas", "(+) Outras receitas e receitas financeiras", reais(outrasReceitas), 1, false),
            linha("resultado", "= Resultado do período", reais(resultado), 0, true));
        DreResponse.Indicadores indicadores = new DreResponse.Indicadores(
            receitaLiquida > 0 ? Numeros.arredondar(((double) lucroBruto / receitaLiquida) * 10000) / 100 : 0.0,
            receitaLiquida > 0 ? Numeros.arredondar(((double) resultado / receitaLiquida) * 10000) / 100 : 0.0,
            quantidade > 0 ? Numeros.arredondar((double) (receitaBruta - descontos) / quantidade) / 100 : 0.0);
        return new DreResponse(inicio, fim, quantidade, linhas, indicadores, porConta);
    }

    private static double reais(long centavos) {
        return centavos / 100.0;
    }

    private static DreResponse.Linha linha(String chave, String rotulo, double valor, int nivel, boolean total) {
        return new DreResponse.Linha(chave, rotulo, valor, nivel, total ? Boolean.TRUE : null);
    }
}
