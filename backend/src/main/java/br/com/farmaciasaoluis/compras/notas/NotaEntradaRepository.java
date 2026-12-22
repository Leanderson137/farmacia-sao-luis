package br.com.farmaciasaoluis.compras.notas;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

import br.com.farmaciasaoluis.compras.notas.dto.NotaEntradaItemResponse;
import br.com.farmaciasaoluis.compras.notas.dto.NotaEntradaResponse;
import jakarta.persistence.LockModeType;

interface NotaEntradaRepository extends JpaRepository<NotaEntradaEntity, UUID> {

    /** Nota com o fornecedor, o pedido (se veio de um) e quem lançou. */
    String NOTA = """
        SELECT g.id::text AS id, g.receipt_number::text AS "receiptNumber", g.supplier_id::text AS "supplierId",
          COALESCE(s.trade_name, s.legal_name) AS "supplierName", g.purchase_order_id::text AS "purchaseOrderId",
          po.order_number::text AS "orderNumber", g.invoice_number AS "invoiceNumber", g.invoice_series AS "invoiceSeries",
          g.invoice_key AS "invoiceKey", g.issue_date::text AS "issueDate", g.products_total::numeric AS "productsTotal",
          g.freight::numeric AS freight, g.other_costs::numeric AS "otherCosts", g.discount::numeric AS discount,
          g.total::numeric AS total, g.status, g.notes, g.received_at AS "receivedAt", u.name AS "createdByName"
        FROM goods_receipts g
        JOIN suppliers s ON s.id = g.supplier_id
        JOIN users u ON u.id = g.created_by
        LEFT JOIN purchase_orders po ON po.id = g.purchase_order_id
        """;

    @NativeQuery(NOTA + """
        WHERE (CAST(:fornecedor AS text) IS NULL OR g.supplier_id = CAST(:fornecedor AS uuid))
          AND (CAST(:inicio AS text) IS NULL OR g.issue_date >= CAST(:inicio AS date))
          AND (CAST(:fim AS text) IS NULL OR g.issue_date <= CAST(:fim AS date))
        ORDER BY g.received_at DESC LIMIT 300""")
    List<NotaEntradaResponse> listar(String fornecedor, String inicio, String fim);

    @NativeQuery(NOTA + " WHERE g.id = CAST(:id AS uuid)")
    Optional<NotaEntradaResponse> buscar(String id);

    @NativeQuery("""
        SELECT i.id::text AS id, i.product_id::text AS "productId", p.name AS "productName",
          l.id::text AS "lotId", l.lot_number AS "lotNumber", l.expiration_date::text AS "expirationDate",
          i.quantity, i.invoice_unit_cost::numeric AS "invoiceUnitCost", i.landed_unit_cost::numeric AS "landedUnitCost",
          (i.quantity * i.invoice_unit_cost)::numeric AS total
        FROM goods_receipt_items i JOIN products p ON p.id = i.product_id JOIN lots l ON l.id = i.lot_id
        WHERE i.goods_receipt_id = CAST(:id AS uuid) ORDER BY p.name""")
    List<NotaEntradaItemResponse> itens(String id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from NotaEntradaEntity g where g.id = :id")
    Optional<NotaEntradaEntity> buscarParaAlterar(UUID id);
}
