package br.com.farmaciasaoluis.vendas.venda;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

import br.com.farmaciasaoluis.vendas.venda.dto.ComprovanteResponse;
import br.com.farmaciasaoluis.vendas.venda.dto.VendaResumoResponse;
import jakarta.persistence.LockModeType;

/** Acesso às vendas. Gravar usa a VendaEntity; o histórico e o comprovante são consultas em SQL. */
public interface VendaRepository extends JpaRepository<VendaEntity, UUID> {

    /** Últimas 200 vendas, filtradas por número/CPF, dia ou período (no fuso da farmácia) e situação. */
    @NativeQuery("""
        SELECT s.id::text AS id, s.sale_number::text AS "saleNumber",
          s.customer_name AS "customerName", s.customer_cpf AS "customerCpf", s.total::numeric AS total,
          s.cost_total::numeric AS "costTotal", s.status, s.sold_at AS "soldAt",
          (SELECT string_agg(DISTINCT p.method, ', ') FROM sale_payments p WHERE p.sale_id = s.id) AS "paymentMethods",
          (SELECT COUNT(DISTINCT i.product_id)::int FROM sale_items i WHERE i.sale_id = s.id) AS "productCount",
          (SELECT f.status FROM fiscal_documents f WHERE f.sale_id = s.id) AS "fiscalStatus",
          u.name AS "sellerName"
        FROM sales s
        JOIN users u ON u.id = s.sold_by
        WHERE (:busca = '' OR s.sale_number::text ILIKE '%' || :busca || '%'
            OR (:cpf <> '' AND s.customer_cpf LIKE '%' || :cpf || '%'))
          AND (CAST(:dia AS text) IS NULL OR (s.sold_at AT TIME ZONE 'America/Fortaleza')::date = CAST(:dia AS date))
          AND (CAST(:inicio AS text) IS NULL OR (s.sold_at AT TIME ZONE 'America/Fortaleza')::date >= CAST(:inicio AS date))
          AND (CAST(:fim AS text) IS NULL OR (s.sold_at AT TIME ZONE 'America/Fortaleza')::date <= CAST(:fim AS date))
          AND (CAST(:status AS text) IS NULL OR s.status = CAST(:status AS text))
        ORDER BY s.sold_at DESC
        LIMIT 200""")
    List<VendaResumoResponse> listar(String busca, String cpf, String dia, String inicio, String fim, String status);

    @NativeQuery("""
        SELECT s.id::text AS id, s.sale_number::text AS "saleNumber",
          s.customer_name AS "customerName", s.customer_cpf AS "customerCpf",
          s.subtotal::numeric AS subtotal,
          s.campaign_discount_total::numeric AS "campaignDiscountTotal",
          s.item_discount_total::numeric AS "itemDiscountTotal",
          s.sale_discount_total::numeric AS "saleDiscountTotal",
          s.discount_total::numeric AS "discountTotal",
          s.total::numeric AS total, s.cost_total::numeric AS "costTotal",
          s.status, s.sold_at AS "soldAt", s.cancel_reason AS "cancelReason", s.cancelled_at AS "cancelledAt",
          u.name AS "sellerName",
          (SELECT f.status FROM fiscal_documents f WHERE f.sale_id = s.id) AS "fiscalStatus"
        FROM sales s JOIN users u ON u.id = s.sold_by
        WHERE s.sale_number = CAST(:numero AS bigint)""")
    Optional<ComprovanteResponse.Venda> porNumero(String numero);

    @NativeQuery("""
        SELECT i.id::text AS id, p.name AS "productName", i.product_id::text AS "productId",
          l.lot_number AS "lotNumber", l.expiration_date::text AS "expirationDate",
          i.quantity, i.returned_quantity AS "returnedQuantity",
          i.unit_price::numeric AS "unitPrice", i.unit_cost::numeric AS "unitCost",
          i.campaign_name AS "campaignName",
          i.campaign_discount_amount::numeric AS "campaignDiscountAmount",
          i.discount_amount::numeric AS "discountAmount",
          i.sale_discount_amount::numeric AS "saleDiscountAmount",
          i.line_total::numeric AS "lineTotal"
        FROM sale_items i
        JOIN products p ON p.id = i.product_id
        JOIN lots l ON l.id = i.lot_id
        WHERE i.sale_id = CAST(:venda AS uuid)
        ORDER BY i.created_at, i.id""")
    List<ComprovanteResponse.Item> itens(String venda);

    @NativeQuery("""
        SELECT method, amount::numeric AS amount, amount_received::numeric AS "amountReceived",
          change_given::numeric AS "changeGiven", installments::int AS installments, card_brand AS "cardBrand",
          authorization_code AS "authorizationCode", nsu
        FROM sale_payments WHERE sale_id = CAST(:venda AS uuid) ORDER BY created_at, id""")
    List<ComprovanteResponse.Pagamento> pagamentos(String venda);

    @NativeQuery("""
        SELECT r.return_number::text AS "returnNumber", r.kind, r.reason, r.refund_method AS "refundMethod",
          r.refund_amount::numeric AS "refundAmount", r.created_at AS "createdAt", u.name AS "userName"
        FROM sale_returns r JOIN users u ON u.id = r.created_by WHERE r.sale_id = CAST(:venda AS uuid) ORDER BY r.created_at""")
    List<ComprovanteResponse.Devolucao> devolucoes(String venda);

    @NativeQuery("""
        SELECT prescription_type AS "prescriptionType", prescription_number AS "prescriptionNumber",
          issue_date::text AS "issueDate", prescriber_name AS "prescriberName",
          prescriber_council AS "prescriberCouncil", prescriber_council_number AS "prescriberCouncilNumber",
          prescriber_uf::text AS "prescriberUf", patient_name AS "patientName", buyer_name AS "buyerName"
        FROM prescriptions WHERE sale_id = CAST(:venda AS uuid)""")
    Optional<ComprovanteResponse.Receita> receita(String venda);

    /** A venda travada (usado nas devoluções). */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from VendaEntity s where s.id = :id")
    Optional<VendaEntity> buscarParaAlterar(UUID id);
}
