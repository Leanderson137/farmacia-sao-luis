package br.com.farmaciasaoluis.compras.notas;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.compras.notas.dto.EstornoRequest;
import br.com.farmaciasaoluis.compras.notas.dto.NotaEntradaDetalheResponse;
import br.com.farmaciasaoluis.compras.notas.dto.NotaEntradaFiltro;
import br.com.farmaciasaoluis.compras.notas.dto.NotaEntradaRequest;
import br.com.farmaciasaoluis.compras.notas.dto.NotaEntradaResponse;
import br.com.farmaciasaoluis.comum.operador.Operador;
import br.com.farmaciasaoluis.comum.validacao.Formatos;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;

/** Notas de entrada / recebimento de mercadoria (/api/purchases/receipts). */
@RestController
@RequestMapping("/api/purchases/receipts")
class NotaEntradaController {

    private static final String INVALIDO = "O recebimento é inválido.";

    private final NotaEntradaService notas;
    private final Operador operador;

    NotaEntradaController(NotaEntradaService notas, Operador operador) {
        this.notas = notas;
        this.operador = operador;
    }

    @GetMapping
    List<NotaEntradaResponse> listar(@Valid NotaEntradaFiltro filtro) {
        return notas.listar(filtro);
    }

    @GetMapping("/{id}")
    NotaEntradaDetalheResponse buscar(@PathVariable @Pattern(regexp = Formatos.UUID, message = INVALIDO) String id) {
        return notas.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    NotaEntradaDetalheResponse lancar(@Valid @RequestBody NotaEntradaRequest dados) {
        return notas.lancar(dados, operador.usuarioId());
    }

    @PostMapping("/{id}/cancel")
    NotaEntradaDetalheResponse estornar(@PathVariable @Pattern(regexp = Formatos.UUID, message = INVALIDO) String id,
                                        @Valid @RequestBody EstornoRequest dados) {
        return notas.estornar(id, dados, operador.usuarioId());
    }
}
