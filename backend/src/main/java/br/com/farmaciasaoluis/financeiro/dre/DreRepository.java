package br.com.farmaciasaoluis.financeiro.dre;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import br.com.farmaciasaoluis.financeiro.dre.dto.DreResponse;

/**
 * Consultas da DRE. A DRE não tem tabela própria: soma vendas, devoluções, movimentações de estoque e contas,
 * por isso este repositório só lê (SQL com JdbcClient). Datas comparadas no fuso da farmácia (America/Fortaleza).
 */
@Repository
class DreRepository {

    /** Vendas não canceladas do período. */
    record Vendas(BigDecimal gross, BigDecimal discounts, BigDecimal cost, Integer count) {
    }

    /** Devoluções: valor devolvido, custo que voltou ao estoque e custo perdido. */
    record Devolucoes(BigDecimal amount, BigDecimal cost, BigDecimal lostCost) {
    }

    private final JdbcClient jdbc;

    DreRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    Vendas vendas(String inicio, String fim) {
        return jdbc.sql("""
                SELECT COALESCE(SUM(subtotal), 0)::numeric AS gross, COALESCE(SUM(discount_total), 0)::numeric AS discounts,
                  COALESCE(SUM(cost_total), 0)::numeric AS cost, COUNT(*)::int AS count
                FROM sales WHERE status <> 'cancelled'
                  AND (sold_at AT TIME ZONE 'America/Fortaleza')::date BETWEEN CAST(:inicio AS date) AND CAST(:fim AS date)""")
            .param("inicio", inicio).param("fim", fim).query(Vendas.class).single();
    }

    Devolucoes devolucoes(String inicio, String fim) {
        return jdbc.sql("""
                SELECT COALESCE(SUM(ri.amount), 0)::numeric AS amount,
                  COALESCE(SUM(ri.quantity * si.unit_cost) FILTER (WHERE ri.restock), 0)::numeric AS cost,
                  COALESCE(SUM(ri.quantity * si.unit_cost) FILTER (WHERE NOT ri.restock), 0)::numeric AS lost_cost
                FROM sale_returns r
                JOIN sale_return_items ri ON ri.sale_return_id = r.id
                JOIN sale_items si ON si.id = ri.sale_item_id
                WHERE r.kind = 'return'
                  AND (r.created_at AT TIME ZONE 'America/Fortaleza')::date BETWEEN CAST(:inicio AS date) AND CAST(:fim AS date)""")
            .param("inicio", inicio).param("fim", fim).query(Devolucoes.class).single();
    }

    /** Perdas, inventário e ajustes de estoque, a custo (sem os estornos de nota). */
    BigDecimal perdasDeEstoque(String inicio, String fim) {
        return jdbc.sql("""
                SELECT COALESCE(SUM(-m.quantity_delta * m.unit_cost), 0)::numeric
                FROM movements m
                WHERE m.type IN ('loss', 'inventory', 'adjustment') AND COALESCE(m.ref_type, '') <> 'goods_receipt_cancel'
                  AND (m.moved_at AT TIME ZONE 'America/Fortaleza')::date BETWEEN CAST(:inicio AS date) AND CAST(:fim AS date)""")
            .param("inicio", inicio).param("fim", fim).query(BigDecimal.class).single();
    }

    /** Taxas de cartão das vendas. */
    BigDecimal taxasDeCartao(String inicio, String fim) {
        return jdbc.sql("""
                SELECT COALESCE(SUM(fee_amount), 0)::numeric FROM receivables
                WHERE sale_id IS NOT NULL AND status <> 'cancelled' AND competence_date BETWEEN CAST(:inicio AS date) AND CAST(:fim AS date)""")
            .param("inicio", inicio).param("fim", fim).query(BigDecimal.class).single();
    }

    /** Contas a pagar, a receber (sem vendas) e lançamentos avulsos, somados por conta do plano. */
    List<DreResponse.Detalhe> porContaDoPlano(String inicio, String fim) {
        return jdbc.sql("""
                SELECT c.dre_group AS dre_group, c.kind, c.name, c.code, SUM(x.amount)::numeric AS amount FROM (
                  SELECT chart_account_id, amount FROM payables
                  WHERE status <> 'cancelled' AND competence_date BETWEEN CAST(:inicio AS date) AND CAST(:fim AS date)
                  UNION ALL
                  SELECT chart_account_id, amount FROM receivables
                  WHERE sale_id IS NULL AND status <> 'cancelled' AND competence_date BETWEEN CAST(:inicio AS date) AND CAST(:fim AS date)
                  UNION ALL
                  SELECT chart_account_id, amount FROM financial_transactions
                  WHERE payable_id IS NULL AND receivable_id IS NULL AND sale_id IS NULL AND sale_return_id IS NULL
                    AND transfer_group IS NULL
                    AND (occurred_at AT TIME ZONE 'America/Fortaleza')::date BETWEEN CAST(:inicio AS date) AND CAST(:fim AS date)
                ) x JOIN chart_of_accounts c ON c.id = x.chart_account_id
                WHERE c.dre_group NOT IN ('nao_operacional', 'receita_bruta')
                GROUP BY c.dre_group, c.kind, c.name, c.code ORDER BY c.code""")
            .param("inicio", inicio).param("fim", fim).query(DreResponse.Detalhe.class).list();
    }
}
