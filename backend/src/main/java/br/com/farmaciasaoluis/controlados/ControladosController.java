package br.com.farmaciasaoluis.controlados;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.controlados.dto.LivroFiltro;
import br.com.farmaciasaoluis.controlados.dto.LivroResponse;
import br.com.farmaciasaoluis.controlados.dto.ReceitaFiltro;
import br.com.farmaciasaoluis.controlados.dto.ReceitaResponse;
import br.com.farmaciasaoluis.controlados.dto.SaldoControladoResponse;
import jakarta.validation.Valid;

/** Medicamentos controlados (/api/controlled): livro de registro, saldos e receitas retidas. */
@RestController
@RequestMapping("/api/controlled")
class ControladosController {

    private final ControladosService controlados;

    ControladosController(ControladosService controlados) {
        this.controlados = controlados;
    }

    @GetMapping("/ledger")
    LivroResponse livro(@Valid LivroFiltro filtro) {
        return controlados.livro(filtro);
    }

    @GetMapping("/balances")
    List<SaldoControladoResponse> saldos() {
        return controlados.saldos();
    }

    @GetMapping("/prescriptions")
    List<ReceitaResponse> receitas(@Valid ReceitaFiltro filtro) {
        return controlados.receitas(filtro);
    }
}
