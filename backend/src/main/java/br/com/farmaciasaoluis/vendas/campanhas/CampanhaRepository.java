package br.com.farmaciasaoluis.vendas.campanhas;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;

import br.com.farmaciasaoluis.vendas.campanhas.dto.CampanhaResponse;

interface CampanhaRepository extends JpaRepository<CampanhaEntity, UUID> {

    /** Campanha com o nome do produto ou da categoria. */
    String CAMPANHA = """
        SELECT c.id::text AS id, c.name,
          c.discount_percent::numeric AS "discountPercent",
          c.product_id::text AS "productId", p.name AS "productName",
          c.category_id::text AS "categoryId", cat.name AS "categoryName",
          c.starts_at AS "startsAt", c.ends_at AS "endsAt", c.active,
          c.created_at AS "createdAt", c.updated_at AS "updatedAt"
        FROM sales_campaigns c
        LEFT JOIN products p ON p.id = c.product_id
        LEFT JOIN categories cat ON cat.id = c.category_id
        """;

    /** Campanhas valendo agora, da maior para a menor (a de produto ganha da de categoria no empate). */
    @NativeQuery(CAMPANHA + """
        WHERE c.active = TRUE AND c.starts_at <= NOW() AND c.ends_at > NOW()
        ORDER BY c.discount_percent DESC, c.product_id IS NOT NULL DESC, c.ends_at ASC""")
    List<CampanhaResponse> ativas();

    @NativeQuery(CAMPANHA + " ORDER BY c.created_at DESC, c.id")
    List<CampanhaResponse> listar();

    @NativeQuery(CAMPANHA + " WHERE c.id = CAST(:id AS uuid)")
    Optional<CampanhaResponse> buscar(String id);

    /** A campanha ativa de maior desconto para o produto ou a categoria dele. */
    @NativeQuery("""
        SELECT id::text AS id, name, discount_percent::numeric AS "discountPercent"
        FROM sales_campaigns
        WHERE active = TRUE AND starts_at <= NOW() AND ends_at > NOW()
          AND (product_id = CAST(:produto AS uuid) OR category_id = CAST(:categoria AS uuid))
        ORDER BY discount_percent DESC, product_id IS NOT NULL DESC, ends_at ASC
        LIMIT 1""")
    Optional<CampanhaService.CampanhaAtiva> melhorPara(String produto, String categoria);
}
