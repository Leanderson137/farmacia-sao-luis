package br.com.farmaciasaoluis.compras.pedidos;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.compras.pedidos.dto.PedidoCompraDetalheResponse;
import br.com.farmaciasaoluis.compras.pedidos.dto.PedidoCompraFiltro;
import br.com.farmaciasaoluis.compras.pedidos.dto.PedidoCompraRequest;
import br.com.farmaciasaoluis.compras.pedidos.dto.PedidoCompraResponse;
import br.com.farmaciasaoluis.comum.operador.Operador;
import br.com.farmaciasaoluis.comum.validacao.Formatos;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;

/** Pedidos de compra (/api/purchases/orders). */
@RestController
@RequestMapping("/api/purchases/orders")
class PedidoCompraController {

    private static final String INVALIDO = "O pedido é inválido.";

    private final PedidoCompraService pedidos;
    private final Operador operador;

    PedidoCompraController(PedidoCompraService pedidos, Operador operador) {
        this.pedidos = pedidos;
        this.operador = operador;
    }

    @GetMapping
    List<PedidoCompraResponse> listar(@Valid PedidoCompraFiltro filtro) {
        return pedidos.listar(filtro);
    }

    @GetMapping("/{id}")
    PedidoCompraDetalheResponse buscar(@PathVariable @Pattern(regexp = Formatos.UUID, message = INVALIDO) String id) {
        return pedidos.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    PedidoCompraDetalheResponse cadastrar(@Valid @RequestBody PedidoCompraRequest dados) {
        return pedidos.salvar(null, dados, operador.usuarioId());
    }

    @PutMapping("/{id}")
    PedidoCompraDetalheResponse atualizar(@PathVariable @Pattern(regexp = Formatos.UUID, message = INVALIDO) String id,
                                          @Valid @RequestBody PedidoCompraRequest dados) {
        return pedidos.salvar(id, dados, operador.usuarioId());
    }

    @PostMapping("/{id}/send")
    PedidoCompraDetalheResponse enviar(@PathVariable @Pattern(regexp = Formatos.UUID, message = INVALIDO) String id) {
        return pedidos.mudarStatus(id, "sent", operador.usuarioId());
    }

    @PostMapping("/{id}/cancel")
    PedidoCompraDetalheResponse cancelar(@PathVariable @Pattern(regexp = Formatos.UUID, message = INVALIDO) String id) {
        return pedidos.mudarStatus(id, "cancelled", operador.usuarioId());
    }
}
