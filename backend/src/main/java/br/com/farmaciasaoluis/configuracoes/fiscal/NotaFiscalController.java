package br.com.farmaciasaoluis.configuracoes.fiscal;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.configuracoes.fiscal.dto.NotaFiscalFiltro;
import br.com.farmaciasaoluis.configuracoes.fiscal.dto.NotasFiscaisResponse;
import jakarta.validation.Valid;

/** Notas fiscais das vendas (/api/settings/fiscal-documents). */
@RestController
class NotaFiscalController {

    private final NotaFiscalService notas;

    NotaFiscalController(NotaFiscalService notas) {
        this.notas = notas;
    }

    @GetMapping("/api/settings/fiscal-documents")
    NotasFiscaisResponse listar(@Valid NotaFiscalFiltro filtro) {
        return notas.listar(filtro);
    }
}
