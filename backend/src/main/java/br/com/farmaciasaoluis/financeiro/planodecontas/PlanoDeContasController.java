package br.com.farmaciasaoluis.financeiro.planodecontas;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.comum.operador.Operador;
import br.com.farmaciasaoluis.financeiro.planodecontas.dto.PlanoDeContasCriadaResponse;
import br.com.farmaciasaoluis.financeiro.planodecontas.dto.PlanoDeContasRequest;
import br.com.farmaciasaoluis.financeiro.planodecontas.dto.PlanoDeContasResponse;
import jakarta.validation.Valid;

/** Plano de contas (/api/finance/chart-of-accounts). */
@RestController
@RequestMapping("/api/finance/chart-of-accounts")
class PlanoDeContasController {

    private final PlanoDeContasService plano;
    private final Operador operador;

    PlanoDeContasController(PlanoDeContasService plano, Operador operador) {
        this.plano = plano;
        this.operador = operador;
    }

    @GetMapping
    List<PlanoDeContasResponse> listar() {
        return plano.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    PlanoDeContasCriadaResponse cadastrar(@Valid @RequestBody PlanoDeContasRequest dados) {
        return plano.cadastrar(dados, operador.usuarioId());
    }
}
