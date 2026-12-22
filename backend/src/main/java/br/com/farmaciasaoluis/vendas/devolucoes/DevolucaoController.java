package br.com.farmaciasaoluis.vendas.devolucoes;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.comum.operador.Operador;
import br.com.farmaciasaoluis.comum.validacao.Formatos;
import br.com.farmaciasaoluis.vendas.devolucoes.dto.DevolucaoRequest;
import br.com.farmaciasaoluis.vendas.devolucoes.dto.DevolucaoResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;

/** Cancelamento e devolução de vendas (/api/sales/{id}/returns). */
@RestController
class DevolucaoController {

    private final DevolucaoService devolucoes;
    private final Operador operador;

    DevolucaoController(DevolucaoService devolucoes, Operador operador) {
        this.devolucoes = devolucoes;
        this.operador = operador;
    }

    @PostMapping("/api/sales/{id}/returns")
    @ResponseStatus(HttpStatus.CREATED)
    DevolucaoResponse registrar(@PathVariable @Pattern(regexp = Formatos.UUID, message = "A venda é inválida.") String id,
                                @Valid @RequestBody DevolucaoRequest dados) {
        return devolucoes.registrar(id, dados, operador.usuarioId());
    }
}
