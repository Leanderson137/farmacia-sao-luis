package br.com.farmaciasaoluis.estoque.inventario;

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

import br.com.farmaciasaoluis.comum.operador.Operador;
import br.com.farmaciasaoluis.comum.validacao.Formatos;
import br.com.farmaciasaoluis.estoque.inventario.dto.ContagemRequest;
import br.com.farmaciasaoluis.estoque.inventario.dto.EncerramentoRequest;
import br.com.farmaciasaoluis.estoque.inventario.dto.InventarioDetalheResponse;
import br.com.farmaciasaoluis.estoque.inventario.dto.InventarioRequest;
import br.com.farmaciasaoluis.estoque.inventario.dto.InventarioResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;

/** Inventário (/api/inventory). */
@RestController
@RequestMapping("/api/inventory")
class InventarioController {

    private static final String INVALIDO = "O inventário é inválido.";

    private final InventarioService inventarios;
    private final Operador operador;

    InventarioController(InventarioService inventarios, Operador operador) {
        this.inventarios = inventarios;
        this.operador = operador;
    }

    @GetMapping
    List<InventarioResponse> listar() {
        return inventarios.listar();
    }

    @GetMapping("/{id}")
    InventarioDetalheResponse buscar(@PathVariable @Pattern(regexp = Formatos.UUID, message = INVALIDO) String id) {
        return inventarios.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    InventarioDetalheResponse abrir(@Valid @RequestBody InventarioRequest dados) {
        return inventarios.abrir(dados, operador.usuarioId());
    }

    @PutMapping("/{id}/counts")
    InventarioDetalheResponse gravarContagens(@PathVariable @Pattern(regexp = Formatos.UUID, message = INVALIDO) String id,
                                              @Valid @RequestBody ContagemRequest dados) {
        return inventarios.gravarContagens(id, dados, operador.usuarioId());
    }

    @PostMapping("/{id}/close")
    InventarioDetalheResponse encerrar(@PathVariable @Pattern(regexp = Formatos.UUID, message = INVALIDO) String id,
                                       @Valid @RequestBody EncerramentoRequest dados) {
        return inventarios.encerrar(id, dados, operador.usuarioId());
    }

    @PostMapping("/{id}/cancel")
    InventarioDetalheResponse cancelar(@PathVariable @Pattern(regexp = Formatos.UUID, message = INVALIDO) String id) {
        return inventarios.cancelar(id, operador.usuarioId());
    }
}
