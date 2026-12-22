package br.com.farmaciasaoluis.financeiro.lancamentos;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;

import br.com.farmaciasaoluis.financeiro.lancamentos.dto.LancamentoResponse;

interface LancamentoRepository extends JpaRepository<LancamentoEntity, UUID> {

    /** Extrato: lançamentos da conta (ou de todas), do mais recente para o mais antigo. */
    @NativeQuery("""
        SELECT t.id::text AS id, t.account_id::text AS "accountId", a.name AS "accountName", t.direction,
          t.amount::numeric AS amount, t.occurred_at AS "occurredAt", c.name AS "chartAccountName", c.code AS "chartAccountCode",
          t.description, t.payable_id::text AS "payableId", t.receivable_id::text AS "receivableId",
          t.sale_id::text AS "saleId", t.transfer_group::text AS "transferGroup", u.name AS "userName"
        FROM financial_transactions t
        JOIN financial_accounts a ON a.id = t.account_id
        JOIN chart_of_accounts c ON c.id = t.chart_account_id
        JOIN users u ON u.id = t.created_by
        WHERE (CAST(:conta AS text) IS NULL OR t.account_id = CAST(:conta AS uuid))
          AND (CAST(:inicio AS text) IS NULL OR t.occurred_at >= CAST(:inicio AS date))
          AND (CAST(:fim AS text) IS NULL OR t.occurred_at < CAST(:fim AS date) + INTERVAL '1 day')
        ORDER BY t.occurred_at DESC, t.created_at DESC LIMIT 2000""")
    List<LancamentoResponse> listar(String conta, String inicio, String fim);
}
