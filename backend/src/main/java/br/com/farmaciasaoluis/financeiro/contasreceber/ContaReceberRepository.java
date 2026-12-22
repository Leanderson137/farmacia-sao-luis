package br.com.farmaciasaoluis.financeiro.contasreceber;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

import br.com.farmaciasaoluis.financeiro.contasreceber.dto.ContaReceberResponse;
import jakarta.persistence.LockModeType;

public interface ContaReceberRepository extends JpaRepository<ContaReceberEntity, UUID> {

    /** Contas a receber por vencimento. status: pending, overdue ou um status da tabela. Filtros vazios não filtram. */
    @NativeQuery("""
        SELECT r.id::text AS id, r.description, r.customer_id::text AS "customerId", cu.name AS "customerName",
          r.chart_account_id::text AS "chartAccountId", c.name AS "chartAccountName", r.method,
          r.competence_date::text AS "competenceDate", r.due_date::text AS "dueDate",
          r.gross_amount::numeric AS "grossAmount", r.fee_amount::numeric AS "feeAmount", r.amount::numeric AS amount,
          r.received_amount::numeric AS "receivedAmount", (r.amount - r.received_amount)::numeric AS "openAmount",
          CASE WHEN r.status IN ('open', 'partial') AND r.due_date < CURRENT_DATE THEN TRUE ELSE FALSE END AS overdue,
          r.status, r.sale_id::text AS "saleId", s.sale_number::text AS "saleNumber", r.notes, r.created_at AS "createdAt"
        FROM receivables r
        JOIN chart_of_accounts c ON c.id = r.chart_account_id
        LEFT JOIN customers cu ON cu.id = r.customer_id
        LEFT JOIN sales s ON s.id = r.sale_id
        WHERE CASE COALESCE(CAST(:status AS text), '')
            WHEN '' THEN TRUE
            WHEN 'pending' THEN r.status IN ('open', 'partial')
            WHEN 'overdue' THEN r.status IN ('open', 'partial') AND r.due_date < CURRENT_DATE
            ELSE r.status = CAST(:status AS text)
          END
          AND (CAST(:inicio AS text) IS NULL OR r.due_date >= CAST(:inicio AS date))
          AND (CAST(:fim AS text) IS NULL OR r.due_date <= CAST(:fim AS date))
          AND (CAST(:forma AS text) IS NULL OR r.method = CAST(:forma AS text))
        ORDER BY r.due_date, r.created_at LIMIT 2000""")
    List<ContaReceberResponse> listar(String status, String inicio, String fim, String forma);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ContaReceberEntity r where r.id = :id")
    Optional<ContaReceberEntity> buscarParaAlterar(UUID id);

    /** As contas ainda em aberto de uma venda, da que vence por último para a primeira. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ContaReceberEntity r where r.vendaId = :vendaId and r.status in ('open', 'partial') order by r.vencimento desc")
    List<ContaReceberEntity> emAbertoDaVenda(UUID vendaId);
}
