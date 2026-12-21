package br.com.farmaciasaoluis.produtos.cadastro;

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
import br.com.farmaciasaoluis.produtos.cadastro.dto.ProdutoDetalheResponse;
import br.com.farmaciasaoluis.produtos.cadastro.dto.ProdutoFiltro;
import br.com.farmaciasaoluis.produtos.cadastro.dto.ProdutoPorCodigoResponse;
import br.com.farmaciasaoluis.produtos.cadastro.dto.ProdutoRequest;
import br.com.farmaciasaoluis.produtos.cadastro.dto.ProdutoResponse;
import br.com.farmaciasaoluis.produtos.cadastro.dto.ProdutosResumoResponse;
import br.com.farmaciasaoluis.produtos.cadastro.dto.ProdutosSituacoesResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;

/** Produtos (/api/products). */
@RestController
@RequestMapping("/api/products")
class ProdutoController {

    private final ProdutoService produtos;
    private final Operador operador;

    ProdutoController(ProdutoService produtos, Operador operador) {
        this.produtos = produtos;
        this.operador = operador;
    }

    @GetMapping
    List<ProdutoResponse> listar(@Valid ProdutoFiltro filtro) {
        return produtos.listar(filtro);
    }

    @GetMapping("/overview")
    ProdutosSituacoesResponse situacoes(@Valid ProdutoFiltro filtro) {
        return produtos.contarSituacoes(filtro);
    }

    @GetMapping("/summary")
    ProdutosResumoResponse resumo(@Valid ProdutoFiltro filtro) {
        return produtos.resumir(filtro);
    }

    @GetMapping("/barcode/{code}")
    ProdutoPorCodigoResponse porCodigo(@PathVariable String code) {
        return produtos.buscarPorCodigo(code);
    }

    @GetMapping("/{id}")
    ProdutoDetalheResponse buscar(@PathVariable @Pattern(regexp = Formatos.UUID, message = "O produto é inválido.") String id) {
        return produtos.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    ProdutoDetalheResponse cadastrar(@Valid @RequestBody ProdutoRequest dados) {
        return produtos.cadastrar(dados, operador.usuarioId());
    }

    @PutMapping("/{id}")
    ProdutoDetalheResponse atualizar(@PathVariable @Pattern(regexp = Formatos.UUID, message = "O produto é inválido.") String id,
                                     @Valid @RequestBody ProdutoRequest dados) {
        return produtos.atualizar(id, dados, operador.usuarioId());
    }
}
