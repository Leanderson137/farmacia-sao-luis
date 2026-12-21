package br.com.farmaciasaoluis.financeiro.contaspagar;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.comum.operador.Operador;
import br.com.farmaciasaoluis.comum.validacao.Formatos;
import br.com.farmaciasaoluis.financeiro.contaspagar.dto.AjusteRequest;
import br.com.farmaciasaoluis.financeiro.contaspagar.dto.CancelamentoRequest;
import br.com.farmaciasaoluis.financeiro.contaspagar.dto.ContaAjustadaResponse;
import br.com.farmaciasaoluis.financeiro.contaspagar.dto.ContaCanceladaResponse;
import br.com.farmaciasaoluis.financeiro.contaspagar.dto.ContaPagaResponse;
import br.com.farmaciasaoluis.financeiro.contaspagar.dto.ContaPagarFiltro;
import br.com.farmaciasaoluis.financeiro.contaspagar.dto.ContaPagarRequest;
import br.com.farmaciasaoluis.financeiro.contaspagar.dto.ContaPagarResponse;
import br.com.farmaciasaoluis.financeiro.contaspagar.dto.ContasCriadasResponse;
import br.com.farmaciasaoluis.financeiro.contaspagar.dto.PagamentoRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;

/** Contas a pagar (/api/finance/payables). */
@RestController
@RequestMapping("/api/finance/payables")
class ContaPagarController {

    private static final String INVALIDA = "A conta a pagar é inválido.";

    private final ContaPagarService contas;
    private final Operador operador;

    ContaPagarController(ContaPagarService contas, Operador operador) {
        this.contas = contas;
        this.operador = operador;
    }

    @GetMapping
    List<ContaPagarResponse> listar(@Valid ContaPagarFiltro filtro) {
        return contas.listar(filtro);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ContasCriadasResponse cadastrar(@Valid @RequestBody ContaPagarRequest dados) {
        return contas.cadastrar(dados, operador.usuarioId());
    }

    @PostMapping("/{id}/pay")
    ContaPagaResponse pagar(@PathVariable @Pattern(regexp = Formatos.UUID, message = INVALIDA) String id,
                            @Valid @RequestBody PagamentoRequest dados) {
        return contas.pagar(id, dados, operador.usuarioId());
    }

    @PostMapping("/{id}/cancel")
    ContaCanceladaResponse cancelar(@PathVariable @Pattern(regexp = Formatos.UUID, message = INVALIDA) String id,
                                    @Valid @RequestBody CancelamentoRequest dados) {
        return contas.cancelar(id, dados, operador.usuarioId());
    }

    /** Confirma o valor de uma conta (gastos fixos de valor variável) ou muda o vencimento. */
    @PatchMapping("/{id}")
    ContaAjustadaResponse ajustar(@PathVariable @Pattern(regexp = Formatos.UUID, message = INVALIDA) String id,
                                  @Valid @RequestBody AjusteRequest dados) {
        return contas.ajustar(id, dados, operador.usuarioId());
    }
}
