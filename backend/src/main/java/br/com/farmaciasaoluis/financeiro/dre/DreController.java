package br.com.farmaciasaoluis.financeiro.dre;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.financeiro.dre.dto.DreFiltro;
import br.com.farmaciasaoluis.financeiro.dre.dto.DreResponse;
import jakarta.validation.Valid;

/** DRE gerencial (/api/finance/dre). */
@RestController
class DreController {

    private final DreService dre;

    DreController(DreService dre) {
        this.dre = dre;
    }

    @GetMapping("/api/finance/dre")
    DreResponse calcular(@Valid DreFiltro filtro) {
        return dre.calcular(filtro);
    }
}
