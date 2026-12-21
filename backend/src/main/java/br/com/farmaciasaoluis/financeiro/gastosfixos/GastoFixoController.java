package br.com.farmaciasaoluis.financeiro.gastosfixos;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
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
import br.com.farmaciasaoluis.financeiro.gastosfixos.dto.AtivacaoRequest;
import br.com.farmaciasaoluis.financeiro.gastosfixos.dto.GastoFixoRequest;
import br.com.farmaciasaoluis.financeiro.gastosfixos.dto.GastoFixoSalvoResponse;
import br.com.farmaciasaoluis.financeiro.gastosfixos.dto.GastosFixosResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;

/** Gastos fixos (/api/finance/recurring): aluguel, luz, salários... geram a conta a pagar de cada mês sozinhos. */
@RestController
@RequestMapping("/api/finance/recurring")
class GastoFixoController {

    private static final String INVALIDO = "O gasto fixo é inválido.";

    private final GastoFixoService gastosFixos;
    private final Operador operador;

    GastoFixoController(GastoFixoService gastosFixos, Operador operador) {
        this.gastosFixos = gastosFixos;
        this.operador = operador;
    }

    @GetMapping
    GastosFixosResponse listar() {
        return gastosFixos.listar();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    GastoFixoSalvoResponse cadastrar(@Valid @RequestBody GastoFixoRequest dados) {
        return gastosFixos.cadastrar(dados, operador.usuarioId());
    }

    @PutMapping("/{id}")
    GastoFixoSalvoResponse alterar(@PathVariable @Pattern(regexp = Formatos.UUID, message = INVALIDO) String id,
                                   @Valid @RequestBody GastoFixoRequest dados) {
        return gastosFixos.alterar(id, dados, operador.usuarioId());
    }

    @PostMapping("/{id}/active")
    GastoFixoSalvoResponse ativar(@PathVariable @Pattern(regexp = Formatos.UUID, message = INVALIDO) String id,
                                  @Valid @RequestBody AtivacaoRequest dados) {
        return gastosFixos.ativar(id, dados, operador.usuarioId());
    }

    @DeleteMapping("/{id}")
    GastoFixoSalvoResponse excluir(@PathVariable @Pattern(regexp = Formatos.UUID, message = INVALIDO) String id) {
        return gastosFixos.excluir(id, operador.usuarioId());
    }
}
