package br.com.farmaciasaoluis.estoque.lotes;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.comum.operador.Operador;
import br.com.farmaciasaoluis.comum.validacao.Formatos;
import br.com.farmaciasaoluis.comum.web.MensagemResponse;
import br.com.farmaciasaoluis.estoque.lotes.dto.DescarteRequest;
import br.com.farmaciasaoluis.estoque.lotes.dto.LoteRequest;
import br.com.farmaciasaoluis.estoque.lotes.dto.LoteResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;

/** Lotes (/api/lots). */
@RestController
@RequestMapping("/api/lots")
class LoteController {

    private final LoteService lotes;
    private final Operador operador;

    LoteController(LoteService lotes, Operador operador) {
        this.lotes = lotes;
        this.operador = operador;
    }

    @PutMapping("/{id}")
    LoteResponse corrigir(@PathVariable @Pattern(regexp = Formatos.UUID, message = "O lote é inválido.") String id,
                          @Valid @RequestBody LoteRequest dados) {
        return lotes.corrigir(id, dados, operador.usuarioId());
    }

    @PostMapping("/{id}/discard")
    MensagemResponse descartar(@PathVariable @Pattern(regexp = Formatos.UUID, message = "O lote é inválido.") String id,
                               @Valid @RequestBody DescarteRequest dados) {
        return lotes.descartar(id, dados, operador.usuarioId());
    }
}
