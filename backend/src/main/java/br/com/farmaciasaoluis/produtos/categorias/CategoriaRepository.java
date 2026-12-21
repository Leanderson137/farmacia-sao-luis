package br.com.farmaciasaoluis.produtos.categorias;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;

import br.com.farmaciasaoluis.produtos.categorias.dto.CategoriaResponse;

public interface CategoriaRepository extends JpaRepository<CategoriaEntity, UUID> {

    @NativeQuery("SELECT id::text AS id, name, description FROM categories ORDER BY name")
    List<CategoriaResponse> listar();

    /** Id da categoria com esse nome; cria se não existir. */
    @NativeQuery("""
        INSERT INTO categories (name) VALUES (:nome)
        ON CONFLICT (name) DO UPDATE SET name = EXCLUDED.name RETURNING id::text""")
    String garantir(String nome);
}
