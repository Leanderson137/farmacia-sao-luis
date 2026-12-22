package br.com.farmaciasaoluis.financeiro.contasreceber;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.comum.operador.Operador;
import br.com.farmaciasaoluis.comum.validacao.Formatos;
import br.com.farmaciasaoluis.financeiro.contasreceber.dto.ContaReceberCriadaResponse;
import br.com.farmaciasaoluis.financeiro.contasreceber.dto.ContaReceberFiltro;
import br.com.farmaciasaoluis.financeiro.contasreceber.dto.ContaReceberRequest;
import br.com.farmaciasaoluis.financeiro.contasreceber.dto.ContaReceberResponse;
import br.com.farmaciasaoluis.financeiro.contasreceber.dto.ContaRecebidaResponse;
import br.com.farmaciasaoluis.financeiro.contasreceber.dto.RecebidasResponse;
import br.com.farmaciasaoluis.financeiro.contasreceber.dto.RecebimentoEmLoteRequest;
import br.com.farmaciasaoluis.financeiro.contasreceber.dto.RecebimentoRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;

/** Contas a receber (/api/finance/receivables). */
@RestController
@RequestMapping("/api/finance/receivables")
class ContaReceberController {

    private final ContaReceberService contas;
    private final Operador operador;

    ContaReceberController(ContaReceberService contas, Operador operador) {
        this.contas = contas;
        this.operador = operador;
    }

    @GetMapping
    List<ContaReceberResponse> listar(@Valid ContaReceberFiltro filtro) {
        return contas.listar(filtro);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ContaReceberCriadaResponse cadastrar(@Valid @RequestBody ContaReceberRequest dados) {
        return contas.cadastrar(dados, operador.usuarioId());
    }

    @PostMapping("/receive-many")
    RecebidasResponse receberVarias(@Valid @RequestBody RecebimentoEmLoteRequest dados) {
        return contas.receberVarias(dados, operador.usuarioId());
    }

    @PostMapping("/{id}/receive")
    ContaRecebidaResponse receber(@PathVariable @Pattern(regexp = Formatos.UUID, message = "A conta a receber é inválida.") String id,
                                  @Valid @RequestBody RecebimentoRequest dados) {
        return contas.receber(id, dados, operador.usuarioId());
    }
}
