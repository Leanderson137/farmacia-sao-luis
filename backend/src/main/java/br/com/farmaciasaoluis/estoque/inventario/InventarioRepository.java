package br.com.farmaciasaoluis.estoque.inventario;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

import br.com.farmaciasaoluis.estoque.inventario.dto.InventarioItemResponse;
import br.com.farmaciasaoluis.estoque.inventario.dto.InventarioResponse;
import jakarta.persistence.LockModeType;

/** Acesso aos inventários e aos seus itens (um por lote). */
interface InventarioRepository extends JpaRepository<InventarioEntity, UUID> {

    /** Inventário com quem abriu/encerrou e o resumo da contagem (itens, contados e valor da diferença). */
    String INVENTARIO = """
        SELECT ic.id::text AS id, ic.count_number::text AS "countNumber", ic.description, ic.status,
          ic.category_id::text AS "categoryId", c.name AS "categoryName",
          ic.started_at AS "startedAt", su.name AS "startedByName", ic.closed_at AS "closedAt", cu.name AS "closedByName",
          (SELECT COUNT(*)::int FROM inventory_count_items i WHERE i.inventory_count_id = ic.id) AS "itemCount",
          (SELECT COUNT(*)::int FROM inventory_count_items i WHERE i.inventory_count_id = ic.id AND i.counted_quantity IS NOT NULL) AS "countedCount",
          (SELECT COALESCE(SUM((i.counted_quantity - i.system_quantity) * i.unit_cost), 0)::numeric FROM inventory_count_items i
            WHERE i.inventory_count_id = ic.id AND i.counted_quantity IS NOT NULL) AS "differenceValue"
        FROM inventory_counts ic
        JOIN users su ON su.id = ic.started_by
        LEFT JOIN users cu ON cu.id = ic.closed_by
        LEFT JOIN categories c ON c.id = ic.category_id
        """;

    @NativeQuery(INVENTARIO + " ORDER BY ic.started_at DESC LIMIT 200")
    List<InventarioResponse> listar();

    @NativeQuery(INVENTARIO + " WHERE ic.id = CAST(:id AS uuid)")
    Optional<InventarioResponse> buscar(String id);

    /** Os lotes do inventário, por nome do produto e validade. difference = contado − saldo na abertura. */
    @NativeQuery("""
        SELECT i.id::text AS id, i.lot_id::text AS "lotId", p.id::text AS "productId", p.name AS "productName", p.barcode,
          l.lot_number AS "lotNumber", l.expiration_date::text AS "expirationDate", i.system_quantity AS "systemQuantity",
          i.counted_quantity AS "countedQuantity", i.unit_cost::numeric AS "unitCost",
          CASE WHEN i.counted_quantity IS NULL THEN NULL ELSE i.counted_quantity - i.system_quantity END AS difference
        FROM inventory_count_items i JOIN lots l ON l.id = i.lot_id JOIN products p ON p.id = l.product_id
        WHERE i.inventory_count_id = CAST(:id AS uuid) ORDER BY p.name, l.expiration_date""")
    List<InventarioItemResponse> itens(String id);

    boolean existsByStatus(String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from InventarioEntity i where i.id = :id")
    Optional<InventarioEntity> buscarParaAlterar(UUID id);

    /** Fotografa o saldo atual dos lotes (todos ou de uma categoria). Devolve quantos itens entraram. */
    @Modifying(flushAutomatically = true)
    @NativeQuery("""
        INSERT INTO inventory_count_items (inventory_count_id, lot_id, system_quantity, unit_cost)
        SELECT :inventario, l.id, l.quantity, l.unit_cost
        FROM lots l JOIN products p ON p.id = l.product_id
        WHERE l.status <> 'discarded' AND l.quantity > 0 AND (CAST(:categoria AS text) IS NULL OR p.category_id = CAST(:categoria AS uuid))""")
    int fotografarLotes(UUID inventario, String categoria);

    @Modifying(flushAutomatically = true)
    @NativeQuery("UPDATE inventory_count_items SET counted_quantity = CAST(:contado AS integer) WHERE id = CAST(:item AS uuid) AND inventory_count_id = :inventario")
    int gravarContagem(String item, UUID inventario, Integer contado);

    /** Lote encontrado que não estava na lista: entra no inventário já contado. */
    @Modifying(flushAutomatically = true)
    @NativeQuery("""
        INSERT INTO inventory_count_items (inventory_count_id, lot_id, system_quantity, counted_quantity, unit_cost)
        SELECT :inventario, l.id, l.quantity, CAST(:contado AS integer), l.unit_cost FROM lots l WHERE l.id = CAST(:lote AS uuid)
        ON CONFLICT (inventory_count_id, lot_id) DO UPDATE SET counted_quantity = EXCLUDED.counted_quantity""")
    int incluirLoteContado(UUID inventario, String lote, Integer contado);

    @Modifying(flushAutomatically = true)
    @NativeQuery("UPDATE inventory_count_items SET counted_quantity = 0 WHERE inventory_count_id = :inventario AND counted_quantity IS NULL")
    int zerarNaoContados(UUID inventario);

    /** Diferença de um lote contado. */
    record Diferenca(String lotId, Integer difference) {
    }

    @NativeQuery("""
        SELECT lot_id::text AS "lotId", (counted_quantity - system_quantity) AS difference
        FROM inventory_count_items
        WHERE inventory_count_id = :inventario AND counted_quantity IS NOT NULL AND counted_quantity <> system_quantity""")
    List<Diferenca> diferencas(UUID inventario);
}
