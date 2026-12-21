package br.com.farmaciasaoluis.estoque.validade;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.comum.web.MensagemResponse;
import br.com.farmaciasaoluis.estoque.validade.dto.AlertaFiltro;
import br.com.farmaciasaoluis.estoque.validade.dto.AlertaResponse;
import jakarta.validation.Valid;

/** Alertas de validade (/api/alerts). */
@RestController
@RequestMapping("/api/alerts")
class AlertaController {

    private final AlertaService alertas;

    AlertaController(AlertaService alertas) {
        this.alertas = alertas;
    }

    @GetMapping
    List<AlertaResponse> listar(@Valid AlertaFiltro filtro) {
        return alertas.listar(filtro);
    }

    @PatchMapping("/seen/all")
    MensagemResponse marcarTodos() {
        alertas.marcarTodosComoVistos();
        return new MensagemResponse("Alertas marcados como vistos.");
    }
}
