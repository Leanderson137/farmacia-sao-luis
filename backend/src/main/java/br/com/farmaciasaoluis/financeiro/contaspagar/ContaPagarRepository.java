package br.com.farmaciasaoluis.financeiro.contaspagar;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

import br.com.farmaciasaoluis.financeiro.Financeiro;
import br.com.farmaciasaoluis.financeiro.contaspagar.dto.ContaPagarResponse;
import jakarta.persistence.LockModeType;

public interface ContaPagarRepository extends JpaRepository<ContaPagarEntity, UUID> {

    /**
     * Contas a pagar por vencimento. status: pending (em aberto ou pagas em parte), overdue (pendentes já vencidas)
     * ou um status da tabela. Filtros vazios (null) não filtram.
     */
    @NativeQuery("""
        SELECT p.id::text AS id, p.description, p.supplier_id::text AS "supplierId",
          COALESCE(s.trade_name, s.legal_name) AS "supplierName", p.chart_account_id::text AS "chartAccountId",
          c.name AS "chartAccountName", p.document_number AS "documentNumber",
          p.competence_date::text AS "competenceDate", p.due_date::text AS "dueDate",
          p.amount::numeric AS amount, p.paid_amount::numeric AS "paidAmount",
          (p.amount - p.paid_amount)::numeric AS "openAmount",
          CASE WHEN p.status IN ('open', 'partial') AND p.due_date < CURRENT_DATE THEN TRUE ELSE FALSE END AS overdue,
          p.status, p.installment_number::int AS "installmentNumber", p.installment_total::int AS "installmentTotal",
          p.goods_receipt_id::text AS "goodsReceiptId", p.notes, p.created_at AS "createdAt",
          p.recurring_expense_id::text AS "recurringExpenseId", p.estimated
        FROM payables p
        JOIN chart_of_accounts c ON c.id = p.chart_account_id
        LEFT JOIN suppliers s ON s.id = p.supplier_id
        WHERE CASE COALESCE(CAST(:status AS text), '')
            WHEN '' THEN TRUE
            WHEN 'pending' THEN p.status IN ('open', 'partial')
            WHEN 'overdue' THEN p.status IN ('open', 'partial') AND p.due_date < CURRENT_DATE
            ELSE p.status = CAST(:status AS text)
          END
          AND (CAST(:inicio AS text) IS NULL OR p.due_date >= CAST(:inicio AS date))
          AND (CAST(:fim AS text) IS NULL OR p.due_date <= CAST(:fim AS date))
          AND (CAST(:fornecedor AS text) IS NULL OR p.supplier_id = CAST(:fornecedor AS uuid))
        ORDER BY p.due_date, p.created_at LIMIT 1000""")
    List<ContaPagarResponse> listar(String status, String inicio, String fim, String fornecedor);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ContaPagarEntity p where p.id = :id")
    Optional<ContaPagarEntity> buscarParaAlterar(UUID id);

    /** As parcelas geradas por uma nota de entrada, por vencimento. */
    @NativeQuery("""
        SELECT id::text AS id, description, due_date::text AS "dueDate", amount::numeric AS amount,
          paid_amount::numeric AS "paidAmount", status
        FROM payables WHERE goods_receipt_id = CAST(:nota AS uuid) ORDER BY due_date""")
    List<Financeiro.ParcelaDaNota> parcelasDaNota(String nota);

    List<ContaPagarEntity> findByNotaDeEntradaId(UUID notaDeEntradaId);
}
