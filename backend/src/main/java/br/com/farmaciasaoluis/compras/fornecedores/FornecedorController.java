package br.com.farmaciasaoluis.compras.fornecedores;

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

import br.com.farmaciasaoluis.compras.fornecedores.dto.FornecedorFiltro;
import br.com.farmaciasaoluis.compras.fornecedores.dto.FornecedorRequest;
import br.com.farmaciasaoluis.compras.fornecedores.dto.FornecedorResponse;
import br.com.farmaciasaoluis.comum.operador.Operador;
import br.com.farmaciasaoluis.comum.validacao.Formatos;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;

/** Fornecedores (/api/suppliers). */
@RestController
@RequestMapping("/api/suppliers")
class FornecedorController {

    private final FornecedorService fornecedores;
    private final Operador operador;

    FornecedorController(FornecedorService fornecedores, Operador operador) {
        this.fornecedores = fornecedores;
        this.operador = operador;
    }

    @GetMapping
    List<FornecedorResponse> listar(FornecedorFiltro filtro) {
        return fornecedores.listar(filtro);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    FornecedorResponse cadastrar(@Valid @RequestBody FornecedorRequest dados) {
        return fornecedores.cadastrar(dados, operador.usuarioId());
    }

    @PutMapping("/{id}")
    FornecedorResponse atualizar(@PathVariable @Pattern(regexp = Formatos.UUID, message = "O fornecedor é inválido.") String id,
                                 @Valid @RequestBody FornecedorRequest dados) {
        return fornecedores.atualizar(id, dados, operador.usuarioId());
    }
}
