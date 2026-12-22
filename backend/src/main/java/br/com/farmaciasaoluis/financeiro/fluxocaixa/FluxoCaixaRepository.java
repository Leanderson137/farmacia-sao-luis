package br.com.farmaciasaoluis.financeiro.fluxocaixa;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import br.com.farmaciasaoluis.financeiro.fluxocaixa.dto.FluxoCaixaResponse;

/**
 * Consultas do fluxo de caixa. Não tem tabela própria: soma lançamentos e contas em aberto,
 * por isso este repositório só lê (SQL com JdbcClient).
 */
@Repository
class FluxoCaixaRepository {

    /** Um dia do período: realizado (lançamentos, sem transferências) e previsto (contas em aberto que vencem no dia). */
    record Dia(String day, BigDecimal realizedIn, BigDecimal realizedOut, BigDecimal expectedIn, BigDecimal expectedOut) {
    }

    private final JdbcClient jdbc;

    FluxoCaixaRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Saldo de todas as contas antes do primeiro dia do período. */
    BigDecimal saldoAntesDe(String inicio) {
        return jdbc.sql("""
                SELECT ((SELECT COALESCE(SUM(opening_balance), 0) FROM financial_accounts) +
                  COALESCE(SUM(CASE WHEN direction = 'in' THEN amount ELSE -amount END), 0))::numeric
                FROM financial_transactions WHERE occurred_at < CAST(:inicio AS date)""")
            .param("inicio", inicio).query(BigDecimal.class).single();
    }

    List<Dia> dias(String inicio, String fim) {
        return jdbc.sql("""
                WITH d AS (SELECT generate_series(CAST(:inicio AS date), CAST(:fim AS date), INTERVAL '1 day')::date AS day),
                realized AS (
                  SELECT (t.occurred_at AT TIME ZONE 'America/Fortaleza')::date AS day,
                    SUM(t.amount) FILTER (WHERE t.direction = 'in') AS inflow,
                    SUM(t.amount) FILTER (WHERE t.direction = 'out') AS outflow
                  FROM financial_transactions t WHERE t.transfer_group IS NULL
                  GROUP BY 1
                ),
                expected_in AS (
                  SELECT due_date AS day, SUM(amount - received_amount) AS amount
                  FROM receivables WHERE status IN ('open', 'partial') GROUP BY 1
                ),
                expected_out AS (
                  SELECT due_date AS day, SUM(amount - paid_amount) AS amount
                  FROM payables WHERE status IN ('open', 'partial') GROUP BY 1
                )
                SELECT d.day::text AS day,
                  COALESCE(r.inflow, 0)::numeric AS realized_in, COALESCE(r.outflow, 0)::numeric AS realized_out,
                  COALESCE(ei.amount, 0)::numeric AS expected_in, COALESCE(eo.amount, 0)::numeric AS expected_out
                FROM d
                LEFT JOIN realized r ON r.day = d.day
                LEFT JOIN expected_in ei ON ei.day = d.day
                LEFT JOIN expected_out eo ON eo.day = d.day
                ORDER BY d.day""")
            .param("inicio", inicio).param("fim", fim).query(Dia.class).list();
    }

    /** Contas a receber e a pagar já vencidas antes do período. */
    FluxoCaixaResponse.Atrasadas atrasadas(String inicio) {
        return jdbc.sql("""
                SELECT
                  (SELECT COALESCE(SUM(amount - received_amount), 0) FROM receivables
                    WHERE status IN ('open','partial') AND due_date < CAST(:inicio AS date))::numeric AS receivables,
                  (SELECT COALESCE(SUM(amount - paid_amount), 0) FROM payables
                    WHERE status IN ('open','partial') AND due_date < CAST(:inicio AS date))::numeric AS payables""")
            .param("inicio", inicio).query(FluxoCaixaResponse.Atrasadas.class).single();
    }
}
