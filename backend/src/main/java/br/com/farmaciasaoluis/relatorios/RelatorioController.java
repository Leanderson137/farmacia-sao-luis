package br.com.farmaciasaoluis.relatorios;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.relatorios.dto.AVencerFiltro;
import br.com.farmaciasaoluis.relatorios.dto.AVencerResponse;
import br.com.farmaciasaoluis.relatorios.dto.CurvaAbcResponse;
import br.com.farmaciasaoluis.relatorios.dto.GiroResponse;
import br.com.farmaciasaoluis.relatorios.dto.PerdasResponse;
import br.com.farmaciasaoluis.relatorios.dto.PeriodoFiltro;
import br.com.farmaciasaoluis.relatorios.dto.ValorDoEstoqueResponse;
import br.com.farmaciasaoluis.relatorios.dto.VendasPorDiaResponse;
import jakarta.validation.Valid;

/** Relatórios gerenciais (/api/reports). */
@RestController
@RequestMapping("/api/reports")
class RelatorioController {

    private final RelatorioService relatorios;

    RelatorioController(RelatorioService relatorios) {
        this.relatorios = relatorios;
    }

    @GetMapping("/abc")
    CurvaAbcResponse abc(@Valid PeriodoFiltro filtro) {
        return relatorios.abc(filtro);
    }

    @GetMapping("/turnover")
    GiroResponse giro(@Valid PeriodoFiltro filtro) {
        return relatorios.giro(filtro);
    }

    @GetMapping("/stock-valuation")
    ValorDoEstoqueResponse valorDoEstoque() {
        return relatorios.valorDoEstoque();
    }

    @GetMapping("/sales-by-day")
    VendasPorDiaResponse vendasPorDia(@Valid PeriodoFiltro filtro) {
        return relatorios.vendasPorDia(filtro);
    }

    @GetMapping("/losses")
    PerdasResponse perdas(@Valid PeriodoFiltro filtro) {
        return relatorios.perdas(filtro);
    }

    @GetMapping("/expiring")
    List<AVencerResponse> aVencer(@Valid AVencerFiltro filtro) {
        return relatorios.aVencer(filtro.days());
    }
}
