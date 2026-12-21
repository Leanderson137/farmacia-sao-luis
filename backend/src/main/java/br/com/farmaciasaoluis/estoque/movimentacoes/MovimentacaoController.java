package br.com.farmaciasaoluis.estoque.movimentacoes;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.comum.operador.Operador;
import br.com.farmaciasaoluis.estoque.movimentacoes.dto.MovimentacaoFiltro;
import br.com.farmaciasaoluis.estoque.movimentacoes.dto.MovimentacaoRegistradaResponse;
import br.com.farmaciasaoluis.estoque.movimentacoes.dto.MovimentacaoRequest;
import br.com.farmaciasaoluis.estoque.movimentacoes.dto.MovimentacaoResponse;
import jakarta.validation.Valid;

/** Movimentações de estoque (/api/movements). */
@RestController
@RequestMapping("/api/movements")
class MovimentacaoController {

    private final MovimentacaoService movimentacoes;
    private final Operador operador;

    MovimentacaoController(MovimentacaoService movimentacoes, Operador operador) {
        this.movimentacoes = movimentacoes;
        this.operador = operador;
    }

    @GetMapping
    List<MovimentacaoResponse> listar(@Valid MovimentacaoFiltro filtro) {
        return movimentacoes.listar(filtro);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    MovimentacaoRegistradaResponse registrar(@Valid @RequestBody MovimentacaoRequest dados) {
        return movimentacoes.registrar(dados, operador.usuarioId());
    }
}
