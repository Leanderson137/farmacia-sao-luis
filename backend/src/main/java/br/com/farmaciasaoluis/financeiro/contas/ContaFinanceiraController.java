package br.com.farmaciasaoluis.financeiro.contas;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.comum.operador.Operador;
import br.com.farmaciasaoluis.financeiro.contas.dto.ContaFinanceiraCriadaResponse;
import br.com.farmaciasaoluis.financeiro.contas.dto.ContaFinanceiraRequest;
import br.com.farmaciasaoluis.financeiro.contas.dto.ContaFinanceiraResponse;
import jakarta.validation.Valid;

/** Contas financeiras (/api/finance/accounts). */
@RestController
@RequestMapping("/api/finance/accounts")
class ContaFinanceiraController {

    private final ContaFinanceiraService contas;
    private final Operador operador;

    ContaFinanceiraController(ContaFinanceiraService contas, Operador operador) {
        this.contas = contas;
        this.operador = operador;
    }

    @GetMapping
    List<ContaFinanceiraResponse> listar() {
        return contas.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ContaFinanceiraCriadaResponse cadastrar(@Valid @RequestBody ContaFinanceiraRequest dados) {
        return contas.cadastrar(dados, operador.usuarioId());
    }
}
