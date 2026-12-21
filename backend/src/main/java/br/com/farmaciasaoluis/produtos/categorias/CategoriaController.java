package br.com.farmaciasaoluis.produtos.categorias;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.produtos.categorias.dto.CategoriaResponse;

/** Categorias (/api/categories). */
@RestController
@RequestMapping("/api/categories")
class CategoriaController {

    private final CategoriaService categorias;

    CategoriaController(CategoriaService categorias) {
        this.categorias = categorias;
    }

    @GetMapping
    List<CategoriaResponse> listar() {
        return categorias.listar();
    }
}
