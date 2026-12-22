package br.com.farmaciasaoluis.estoque.movimentacoes;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;

import br.com.farmaciasaoluis.estoque.movimentacoes.dto.MovimentacaoResponse;

/** Acesso às movimentações. Gravar é feito pela porta de entrada do estoque (Estoque). */
public interface MovimentacaoRepository extends JpaRepository<MovimentacaoEntity, UUID> {

    /** Histórico, da mais recente para a mais antiga. Filtros vazios (null) não filtram. */
    @NativeQuery("""
        SELECT m.id::text AS id, m.type, m.quantity_delta AS "quantityDelta", m.balance_after AS "balanceAfter",
          (m.balance_after - m.quantity_delta) AS "balanceBefore",
          m.unit_cost::numeric AS "unitCost", (ABS(m.quantity_delta) * m.unit_cost)::numeric AS "totalCost",
          m.loss_reason AS "lossReason", m.reason, m.ref_type AS "refType", m.ref_id::text AS "refId",
          m.moved_at AS "movedAt", l.id::text AS "lotId", l.lot_number AS "lotNumber",
          l.expiration_date::text AS "expirationDate", p.id::text AS "productId", p.name AS "productName",
          p.barcode, c.name AS "categoryName", u.name AS "userName"
        FROM movements m
        JOIN lots l ON l.id = m.lot_id
        JOIN products p ON p.id = l.product_id
        JOIN categories c ON c.id = p.category_id
        JOIN users u ON u.id = m.user_id
        WHERE (CAST(:produto AS text) IS NULL OR l.product_id = CAST(:produto AS uuid))
          AND (CAST(:lote AS text) IS NULL OR m.lot_id = CAST(:lote AS uuid))
          AND (CAST(:tipo AS text) IS NULL OR m.type = CAST(:tipo AS text))
          AND (CAST(:inicio AS text) IS NULL OR m.moved_at >= CAST(:inicio AS date))
          AND (CAST(:fim AS text) IS NULL OR m.moved_at < CAST(:fim AS date) + INTERVAL '1 day')
        ORDER BY m.moved_at DESC, m.created_at DESC
        LIMIT :limite""")
    List<MovimentacaoResponse> listar(String produto, String lote, String tipo, String inicio, String fim, int limite);
}
