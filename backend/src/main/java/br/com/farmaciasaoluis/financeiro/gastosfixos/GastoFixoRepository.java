package br.com.farmaciasaoluis.financeiro.gastosfixos;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

import br.com.farmaciasaoluis.financeiro.gastosfixos.dto.GastoFixoResponse;
import jakarta.persistence.LockModeType;

/**
 * Acesso aos gastos fixos e às contas a pagar que eles geram (uma por mês).
 * As contas geradas são criadas e atualizadas em grupo, por isso essas operações são escritas em SQL.
 */
interface GastoFixoRepository extends JpaRepository<GastoFixoEntity, UUID> {

    /** Gastos fixos com a conta do mês atual de cada um e quantas já foram pagas. */
    @NativeQuery("""
        SELECT r.id::text AS id, r.description, r.chart_account_id::text AS "chartAccountId", c.name AS "chartAccountName",
          r.supplier_id::text AS "supplierId", COALESCE(s.trade_name, s.legal_name) AS "supplierName",
          r.amount::numeric AS amount, r.due_day::int AS "dueDay", r.variable_amount AS "variableAmount",
          r.starts_on::text AS "startsOn", r.ends_on::text AS "endsOn", r.active, r.notes,
          cur.id AS "currentPayableId", cur.status AS "currentStatus", cur.due_date AS "currentDueDate",
          cur.amount AS "currentAmount", cur.estimated AS "currentEstimated",
          (SELECT COUNT(*)::int FROM payables pp WHERE pp.recurring_expense_id = r.id AND pp.status = 'paid') AS "paidCount"
        FROM recurring_expenses r
        JOIN chart_of_accounts c ON c.id = r.chart_account_id
        LEFT JOIN suppliers s ON s.id = r.supplier_id
        LEFT JOIN LATERAL (
          SELECT p.id::text AS id, p.status, p.due_date::text AS due_date, p.amount::numeric AS amount, p.estimated
          FROM payables p
          WHERE p.recurring_expense_id = r.id AND date_trunc('month', p.competence_date::timestamp) = date_trunc('month', CURRENT_DATE::timestamp)
          LIMIT 1
        ) cur ON TRUE
        ORDER BY r.active DESC, r.due_day, r.description""")
    List<GastoFixoResponse> listar();

    List<GastoFixoEntity> findByAtivoTrue();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from GastoFixoEntity r where r.id = :id")
    Optional<GastoFixoEntity> buscarParaAlterar(UUID id);

    /** O gasto fixo como está gravado (JSON), para o "antes" da auditoria. */
    @NativeQuery("SELECT to_jsonb(r)::text FROM recurring_expenses r WHERE r.id = :id")
    String comoJson(UUID id);

    /** Cria a conta do mês se ainda não existir (uma por gasto e mês). Devolve 1 se criou. */
    @Modifying(flushAutomatically = true)
    @NativeQuery("""
        INSERT INTO payables (description, supplier_id, chart_account_id, competence_date, due_date, amount,
          recurring_expense_id, estimated, notes, created_by)
        SELECT :descricao, CAST(:fornecedor AS uuid), :categoria, :vencimento, :vencimento, :valor, :gastoFixo, :estimada, 'Gerada pelo gasto fixo', :criadoPor
        WHERE NOT EXISTS (
          SELECT 1 FROM payables WHERE recurring_expense_id = :gastoFixo
            AND date_trunc('month', competence_date::timestamp) = date_trunc('month', CAST(:vencimento AS timestamp)))
        ON CONFLICT DO NOTHING""")
    int gerarContaDoMes(String descricao, String fornecedor, UUID categoria, java.time.LocalDate vencimento, java.math.BigDecimal valor,
                        UUID gastoFixo, boolean estimada, UUID criadoPor);

    /** Uma conta futura ainda não paga do gasto fixo: o id e o mês de competência. */
    record ContaFutura(String id, String competence) {
    }

    @NativeQuery("""
        SELECT id::text AS id, competence_date::text AS competence FROM payables
        WHERE recurring_expense_id = :gastoFixo AND status = 'open' AND paid_amount = 0 AND due_date >= CURRENT_DATE""")
    List<ContaFutura> contasFuturasEmAberto(UUID gastoFixo);

    @Modifying(flushAutomatically = true)
    @NativeQuery("""
        UPDATE payables SET amount = :valor, due_date = :vencimento, competence_date = :vencimento, estimated = :estimada, updated_at = NOW()
        WHERE id = CAST(:conta AS uuid)""")
    int atualizarContaFutura(String conta, java.math.BigDecimal valor, java.time.LocalDate vencimento, boolean estimada);

    /** Leva a categoria e o fornecedor novos para as contas futuras ainda não pagas. */
    @Modifying(flushAutomatically = true)
    @NativeQuery("""
        UPDATE payables SET chart_account_id = :categoria, supplier_id = CAST(:fornecedor AS uuid), updated_at = NOW()
        WHERE recurring_expense_id = :gastoFixo AND status = 'open' AND paid_amount = 0 AND due_date >= CURRENT_DATE""")
    int atualizarCategoriaDasContasFuturas(UUID gastoFixo, UUID categoria, String fornecedor);

    /** Pausa: cancela as contas futuras ainda não pagas. */
    @Modifying(flushAutomatically = true)
    @NativeQuery("""
        UPDATE payables SET status = 'cancelled', notes = COALESCE(notes || ' · ', '') || 'Gasto fixo pausado', updated_at = NOW()
        WHERE recurring_expense_id = :gastoFixo AND status = 'open' AND paid_amount = 0 AND due_date > CURRENT_DATE""")
    int cancelarContasFuturas(UUID gastoFixo);

    /** Retomada: as contas canceladas pela pausa voltam a ficar em aberto. */
    @Modifying(flushAutomatically = true)
    @NativeQuery("""
        UPDATE payables SET status = 'open', notes = NULLIF(regexp_replace(notes, '( · )?Gasto fixo pausado$', ''), ''), updated_at = NOW()
        WHERE recurring_expense_id = :gastoFixo AND status = 'cancelled' AND paid_amount = 0 AND notes LIKE '%Gasto fixo pausado'
          AND due_date >= CURRENT_DATE""")
    int reabrirContasCanceladasPelaPausa(UUID gastoFixo);

    /** Remove as contas futuras em aberto (as pagas continuam no histórico). */
    @Modifying(flushAutomatically = true)
    @NativeQuery("""
        DELETE FROM payables WHERE recurring_expense_id = :gastoFixo AND status IN ('open', 'cancelled') AND paid_amount = 0
          AND due_date >= CURRENT_DATE AND NOT EXISTS (SELECT 1 FROM financial_transactions t WHERE t.payable_id = payables.id)""")
    int removerContasFuturas(UUID gastoFixo);
}
