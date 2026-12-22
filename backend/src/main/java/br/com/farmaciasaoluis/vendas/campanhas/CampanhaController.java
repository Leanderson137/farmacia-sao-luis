package br.com.farmaciasaoluis.vendas.campanhas;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.comum.operador.Operador;
import br.com.farmaciasaoluis.comum.validacao.Formatos;
import br.com.farmaciasaoluis.comum.web.MensagemResponse;
import br.com.farmaciasaoluis.vendas.campanhas.dto.CampanhaRequest;
import br.com.farmaciasaoluis.vendas.campanhas.dto.CampanhaResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;

/** Campanhas de desconto (/api/campaigns). */
@RestController
@RequestMapping("/api/campaigns")
class CampanhaController {

    private final CampanhaService campanhas;
    private final Operador operador;

    CampanhaController(CampanhaService campanhas, Operador operador) {
        this.campanhas = campanhas;
        this.operador = operador;
    }

    @GetMapping("/active")
    List<CampanhaResponse> ativas() {
        return campanhas.ativas();
    }

    @GetMapping
    List<CampanhaResponse> listar() {
        return campanhas.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    CampanhaResponse cadastrar(@Valid @RequestBody CampanhaRequest dados) {
        return campanhas.cadastrar(dados, operador.usuarioId());
    }

    @PutMapping("/{id}")
    CampanhaResponse atualizar(@PathVariable @Pattern(regexp = Formatos.UUID, message = "A campanha é inválida.") String id, @Valid @RequestBody CampanhaRequest dados) {
        return campanhas.atualizar(id, dados);
    }

    @DeleteMapping("/{id}")
    MensagemResponse excluir(@PathVariable @Pattern(regexp = Formatos.UUID, message = "A campanha é inválida.") String id) {
        campanhas.excluir(id);
        return new MensagemResponse("Campanha removida.");
    }
}
