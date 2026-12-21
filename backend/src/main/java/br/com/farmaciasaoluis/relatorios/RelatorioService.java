package br.com.farmaciasaoluis.relatorios;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.relatorios.dto.AVencerResponse;
import br.com.farmaciasaoluis.relatorios.dto.CurvaAbcResponse;
import br.com.farmaciasaoluis.relatorios.dto.GiroResponse;
import br.com.farmaciasaoluis.relatorios.dto.PerdasResponse;
import br.com.farmaciasaoluis.relatorios.dto.PeriodoFiltro;
import br.com.farmaciasaoluis.relatorios.dto.ValorDoEstoqueResponse;
import br.com.farmaciasaoluis.relatorios.dto.VendasPorDiaResponse;

/** Relatórios gerenciais: curva ABC, giro, valor do estoque, vendas por dia, perdas e validades. */
@Service
@Transactional(readOnly = true)
class RelatorioService {

    private final RelatorioRepository repository;

    RelatorioService(RelatorioRepository repository) {
        this.repository = repository;
    }

    private record Periodo(String inicio, String fim) {
    }

    /** O período informado; sem datas, os últimos N dias até hoje. */
    private static Periodo periodo(PeriodoFiltro filtro, int diasPadrao) {
        String hoje = Datas.hojeUtc();
        String inicio = Datas.dia(filtro.start());
        String fim = Datas.dia(filtro.end());
        return new Periodo(inicio != null ? inicio : Datas.somaDias(hoje, -(diasPadrao - 1)), fim != null ? fim : hoje);
    }

    /** Curva ABC por faturamento no período (padrão: 90 dias). */
    CurvaAbcResponse abc(PeriodoFiltro filtro) {
        Periodo p = periodo(filtro, 90);
        return new CurvaAbcResponse(p.inicio(), p.fim(), repository.curvaAbc(p.inicio(), p.fim()));
    }

    /** Giro e cobertura. Os totais são de todos os produtos; a lista volta limitada a 300 (são milhares com a tabela da ANVISA). */
    GiroResponse giro(PeriodoFiltro filtro) {
        Periodo p = periodo(filtro, 90);
        List<GiroResponse.Item> itens = repository.giro(p.inicio(), p.fim());
        List<GiroResponse.Item> parados = itens.stream().filter(i -> i.soldQuantity() == 0 && i.stockQuantity() > 0).toList();
        double valorParado = 0;
        for (GiroResponse.Item item : parados) valorParado += item.stockValue();
        return new GiroResponse(p.inicio(), p.fim(), itens.size(), parados.size(), valorParado, itens.subList(0, Math.min(300, itens.size())));
    }

    /** Valor do estoque por categoria (custo dos lotes) e o total. */
    ValorDoEstoqueResponse valorDoEstoque() {
        List<ValorDoEstoqueResponse.Categoria> categorias = repository.valorDoEstoquePorCategoria();
        long unidades = 0;
        double custo = 0;
        double venda = 0;
        double vencido = 0;
        for (ValorDoEstoqueResponse.Categoria c : categorias) {
            unidades += c.units();
            custo += c.costValue();
            venda += c.saleValue();
            vencido += c.expiredValue();
        }
        return new ValorDoEstoqueResponse(categorias, new ValorDoEstoqueResponse.Total(unidades, custo, venda, vencido));
    }

    /** Vendas por dia (padrão: 30 dias), com custo e lucro bruto, e por forma de pagamento. */
    VendasPorDiaResponse vendasPorDia(PeriodoFiltro filtro) {
        Periodo p = periodo(filtro, 30);
        return new VendasPorDiaResponse(p.inicio(), p.fim(), repository.vendasPorDia(p.inicio(), p.fim()), repository.vendasPorForma(p.inicio(), p.fim()));
    }

    /** Perdas de estoque no período (padrão: 90 dias), por produto e somadas por motivo. */
    PerdasResponse perdas(PeriodoFiltro filtro) {
        Periodo p = periodo(filtro, 90);
        List<PerdasResponse.Item> itens = repository.perdas(p.inicio(), p.fim());
        Map<String, double[]> porMotivo = new LinkedHashMap<>();
        for (PerdasResponse.Item item : itens) {
            double[] soma = porMotivo.computeIfAbsent(item.lossReason(), k -> new double[2]);
            soma[0] += item.quantity();
            soma[1] += item.value();
        }
        List<PerdasResponse.Motivo> motivos = new ArrayList<>();
        porMotivo.forEach((motivo, soma) -> motivos.add(new PerdasResponse.Motivo(motivo, soma[0], soma[1])));
        return new PerdasResponse(p.inicio(), p.fim(), itens, motivos);
    }

    /** Lotes vencidos ou a vencer nos próximos N dias (padrão 60). */
    List<AVencerResponse> aVencer(Integer dias) {
        return repository.aVencer(Objects.requireNonNullElse(dias, 60));
    }
}
