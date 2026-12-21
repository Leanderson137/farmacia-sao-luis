package br.com.farmaciasaoluis.produtos.categorias;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.produtos.categorias.dto.CategoriaResponse;

/** Categorias de produtos. */
@Service
class CategoriaService {

    private final CategoriaRepository repository;

    CategoriaService(CategoriaRepository repository) {
        this.repository = repository;
    }

    /** Todas as categorias, em ordem alfabética. */
    @Transactional(readOnly = true)
    List<CategoriaResponse> listar() {
        return repository.listar();
    }
}
