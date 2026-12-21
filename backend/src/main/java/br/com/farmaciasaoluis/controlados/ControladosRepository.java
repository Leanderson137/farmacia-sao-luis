package br.com.farmaciasaoluis.controlados;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;

import br.com.farmaciasaoluis.controlados.dto.MovimentoControladoResponse;
import br.com.farmaciasaoluis.controlados.dto.ReceitaResponse;
import br.com.farmaciasaoluis.controlados.dto.SaldoControladoResponse;
import br.com.farmaciasaoluis.controlados.dto.SaldoInicialResponse;

/**
 * Receitas retidas e as consultas do livro de controlados. O livro junta movimentações, lotes, notas e vendas,
 * por isso é escrito em SQL. Datas comparadas no fuso da farmácia (America/Fortaleza).
 */
interface ControladosRepository extends JpaRepository<ReceitaEntity, UUID> {

    /** Movimentações de controlados no período, com a nota de entrada ou a receita da venda. */
    @NativeQuery("""
        SELECT m.id::text AS id, m.moved_at AS "movedAt", m.type, m.quantity_delta AS "quantityDelta",
          m.balance_after AS "lotBalanceAfter", m.reason, m.loss_reason AS "lossReason",
          p.id::text AS "productId", p.name AS "productName", p.active_ingredient AS "activeIngredient",
          p.concentration, p.presentation, p.control_list AS "controlList", p.anvisa_registration AS "anvisaRegistration",
          l.lot_number AS "lotNumber", l.expiration_date::text AS "expirationDate", u.name AS "userName",
          g.invoice_number AS "invoiceNumber", COALESCE(sup.trade_name, sup.legal_name) AS "supplierName",
          s.sale_number::text AS "saleNumber",
          pr.prescription_type AS "prescriptionType", pr.prescription_number AS "prescriptionNumber",
          pr.issue_date::text AS "prescriptionDate", pr.prescriber_name AS "prescriberName",
          pr.prescriber_council AS "prescriberCouncil", pr.prescriber_council_number AS "prescriberCouncilNumber",
          pr.prescriber_uf::text AS "prescriberUf", pr.patient_name AS "patientName", pr.buyer_name AS "buyerName",
          pr.buyer_document_type AS "buyerDocumentType", pr.buyer_document AS "buyerDocument"
        FROM movements m
        JOIN lots l ON l.id = m.lot_id
        JOIN products p ON p.id = l.product_id
        JOIN users u ON u.id = m.user_id
        LEFT JOIN goods_receipts g ON m.ref_type = 'goods_receipt' AND g.id = m.ref_id
        LEFT JOIN suppliers sup ON sup.id = g.supplier_id
        LEFT JOIN sales s ON m.ref_type = 'sale' AND s.id = m.ref_id
        LEFT JOIN prescriptions pr ON pr.sale_id = s.id
        WHERE p.control_list IS NOT NULL
          AND (CAST(:produto AS text) IS NULL OR p.id = CAST(:produto AS uuid))
          AND (m.moved_at AT TIME ZONE 'America/Fortaleza')::date BETWEEN CAST(:inicio AS date) AND CAST(:fim AS date)
        ORDER BY p.name, m.moved_at, m.created_at""")
    List<MovimentoControladoResponse> movimentacoes(String produto, String inicio, String fim);

    /** Saldo de cada produto antes do período, para montar o saldo corrido. */
    @NativeQuery("""
        SELECT l.product_id::text AS "productId", COALESCE(SUM(m.quantity_delta), 0)::int AS balance
        FROM movements m JOIN lots l ON l.id = m.lot_id JOIN products p ON p.id = l.product_id
        WHERE p.control_list IS NOT NULL AND (CAST(:produto AS text) IS NULL OR p.id = CAST(:produto AS uuid))
          AND (m.moved_at AT TIME ZONE 'America/Fortaleza')::date < CAST(:inicio AS date)
        GROUP BY l.product_id""")
    List<SaldoInicialResponse> saldosAntesDe(String produto, String inicio);

    /** Saldo atual de controlados por produto e lote. */
    @NativeQuery("""
        SELECT p.id::text AS "productId", p.name AS "productName", p.active_ingredient AS "activeIngredient",
          p.control_list AS "controlList", p.anvisa_registration AS "anvisaRegistration",
          l.lot_number AS "lotNumber", l.expiration_date::text AS "expirationDate", l.quantity
        FROM lots l JOIN products p ON p.id = l.product_id
        WHERE p.control_list IS NOT NULL AND l.quantity > 0
        ORDER BY p.name, l.expiration_date""")
    List<SaldoControladoResponse> saldos();

    /** Receitas retidas, da venda mais recente para a mais antiga, com os itens controlados da venda (JSON). */
    @NativeQuery("""
        SELECT pr.id::text AS id, s.sale_number::text AS "saleNumber", s.sold_at AS "soldAt", s.status AS "saleStatus",
          pr.prescription_type AS "prescriptionType", pr.prescription_number AS "prescriptionNumber",
          pr.issue_date::text AS "issueDate", pr.prescriber_name AS "prescriberName",
          pr.prescriber_council AS "prescriberCouncil", pr.prescriber_council_number AS "prescriberCouncilNumber",
          pr.prescriber_uf::text AS "prescriberUf", pr.patient_name AS "patientName", pr.buyer_name AS "buyerName",
          pr.buyer_document_type AS "buyerDocumentType", pr.buyer_document AS "buyerDocument", u.name AS "registeredByName",
          (SELECT json_agg(json_build_object('productName', p.name, 'lotNumber', l.lot_number, 'quantity', i.quantity))
             FROM sale_items i JOIN products p ON p.id = i.product_id JOIN lots l ON l.id = i.lot_id
             WHERE i.sale_id = s.id AND (p.control_list IS NOT NULL OR p.retains_prescription))::text AS items
        FROM prescriptions pr JOIN sales s ON s.id = pr.sale_id JOIN users u ON u.id = pr.registered_by
        WHERE (CAST(:inicio AS text) IS NULL OR (s.sold_at AT TIME ZONE 'America/Fortaleza')::date >= CAST(:inicio AS date))
          AND (CAST(:fim AS text) IS NULL OR (s.sold_at AT TIME ZONE 'America/Fortaleza')::date <= CAST(:fim AS date))
          AND (CAST(:busca AS text) IS NULL OR LOWER(pr.patient_name) LIKE CAST(:busca AS text)
            OR LOWER(pr.prescriber_name) LIKE CAST(:busca AS text) OR LOWER(pr.buyer_name) LIKE CAST(:busca AS text))
        ORDER BY s.sold_at DESC LIMIT 1000""")
    List<ReceitaResponse> receitas(String inicio, String fim, String busca);
}
