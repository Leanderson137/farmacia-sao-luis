package br.com.farmaciasaoluis.financeiro.fluxocaixa;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.financeiro.fluxocaixa.dto.FluxoCaixaFiltro;
import br.com.farmaciasaoluis.financeiro.fluxocaixa.dto.FluxoCaixaResponse;
import jakarta.validation.Valid;

/** Fluxo de caixa (/api/finance/cash-flow). */
@RestController
class FluxoCaixaController {

    private final FluxoCaixaService fluxo;

    FluxoCaixaController(FluxoCaixaService fluxo) {
        this.fluxo = fluxo;
    }

    @GetMapping("/api/finance/cash-flow")
    FluxoCaixaResponse calcular(@Valid FluxoCaixaFiltro filtro) {
        return fluxo.calcular(filtro);
    }
}
