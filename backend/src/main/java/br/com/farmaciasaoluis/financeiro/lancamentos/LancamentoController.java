package br.com.farmaciasaoluis.financeiro.lancamentos;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.comum.operador.Operador;
import br.com.farmaciasaoluis.financeiro.lancamentos.dto.LancamentoCriadoResponse;
import br.com.farmaciasaoluis.financeiro.lancamentos.dto.LancamentoFiltro;
import br.com.farmaciasaoluis.financeiro.lancamentos.dto.LancamentoRequest;
import br.com.farmaciasaoluis.financeiro.lancamentos.dto.LancamentoResponse;
import jakarta.validation.Valid;

/** Lançamentos (/api/finance/transactions). */
@RestController
@RequestMapping("/api/finance/transactions")
class LancamentoController {

    private final LancamentoService lancamentos;
    private final Operador operador;

    LancamentoController(LancamentoService lancamentos, Operador operador) {
        this.lancamentos = lancamentos;
        this.operador = operador;
    }

    @GetMapping
    List<LancamentoResponse> listar(@Valid LancamentoFiltro filtro) {
        return lancamentos.listar(filtro);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    LancamentoCriadoResponse lancar(@Valid @RequestBody LancamentoRequest dados) {
        return lancamentos.lancar(dados, operador.usuarioId());
    }
}
