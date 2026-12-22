package br.com.farmaciasaoluis.compras.pedidos;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

import br.com.farmaciasaoluis.compras.pedidos.dto.PedidoCompraItemResponse;
import br.com.farmaciasaoluis.compras.pedidos.dto.PedidoCompraResponse;
import jakarta.persistence.LockModeType;

interface PedidoCompraRepository extends JpaRepository<PedidoCompraEntity, UUID> {

    /** Pedido com o fornecedor, quem criou e quantos produtos tem. */
    String PEDIDO = """
        SELECT o.id::text AS id, o.order_number::text AS "orderNumber", o.supplier_id::text AS "supplierId",
          COALESCE(s.trade_name, s.legal_name) AS "supplierName", o.status, o.expected_date::text AS "expectedDate",
          o.notes, o.total::numeric AS total, o.created_at AS "createdAt", u.name AS "createdByName",
          (SELECT COUNT(*)::int FROM purchase_order_items i WHERE i.purchase_order_id = o.id) AS "itemCount"
        FROM purchase_orders o JOIN suppliers s ON s.id = o.supplier_id JOIN users u ON u.id = o.created_by
        """;

    @NativeQuery(PEDIDO + """
        WHERE (CAST(:status AS text) IS NULL OR o.status = CAST(:status AS text))
          AND (CAST(:fornecedor AS text) IS NULL OR o.supplier_id = CAST(:fornecedor AS uuid))
        ORDER BY o.created_at DESC LIMIT 300""")
    List<PedidoCompraResponse> listar(String status, String fornecedor);

    @NativeQuery(PEDIDO + " WHERE o.id = CAST(:id AS uuid)")
    Optional<PedidoCompraResponse> buscar(String id);

    @NativeQuery("""
        SELECT i.id::text AS id, i.product_id::text AS "productId", p.name AS "productName", p.barcode,
          i.quantity, i.received_quantity AS "receivedQuantity", i.unit_cost::numeric AS "unitCost",
          (i.quantity * i.unit_cost)::numeric AS total
        FROM purchase_order_items i JOIN products p ON p.id = i.product_id
        WHERE i.purchase_order_id = CAST(:id AS uuid) ORDER BY p.name""")
    List<PedidoCompraItemResponse> itens(String id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from PedidoCompraEntity o where o.id = :id")
    Optional<PedidoCompraEntity> buscarParaAlterar(UUID id);
}
