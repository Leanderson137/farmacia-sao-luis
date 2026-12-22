package br.com.farmaciasaoluis.relatorios;

import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import br.com.farmaciasaoluis.relatorios.dto.AVencerResponse;
import br.com.farmaciasaoluis.relatorios.dto.CurvaAbcResponse;
import br.com.farmaciasaoluis.relatorios.dto.GiroResponse;
import br.com.farmaciasaoluis.relatorios.dto.PerdasResponse;
import br.com.farmaciasaoluis.relatorios.dto.ValorDoEstoqueResponse;
import br.com.farmaciasaoluis.relatorios.dto.VendasPorDiaResponse;

/**
 * Consultas dos relatórios. Os relatórios não têm tabela própria: só leem vendas, lotes e movimentações,
 * por isso este repositório só lê (SQL com JdbcClient). Datas comparadas no fuso da farmácia (America/Fortaleza).
 */
@Repository
class RelatorioRepository {

    private final JdbcClient jdbc;

    RelatorioRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Faturamento por produto no período (vendas não canceladas), com a classe ABC. */
    List<CurvaAbcResponse.Item> curvaAbc(String inicio, String fim) {
        return jdbc.sql("""
                WITH sold AS (
                  SELECT p.id::text AS "productId", p.name AS "productName", c.name AS "categoryName",
                    SUM(i.quantity - i.returned_quantity)::int AS quantity,
                    SUM(i.line_total * (i.quantity - i.returned_quantity)::numeric / i.quantity)::numeric AS revenue,
                    SUM(i.unit_cost * (i.quantity - i.returned_quantity))::numeric AS cost
                  FROM sale_items i JOIN sales s ON s.id = i.sale_id
                  JOIN products p ON p.id = i.product_id JOIN categories c ON c.id = p.category_id
                  WHERE s.status <> 'cancelled'
                    AND (s.sold_at AT TIME ZONE 'America/Fortaleza')::date BETWEEN CAST(:inicio AS date) AND CAST(:fim AS date)
                  GROUP BY p.id, p.name, c.name
                  HAVING SUM(i.quantity - i.returned_quantity) > 0
                ), ranked AS (
                  SELECT *, SUM(revenue) OVER () AS total_revenue,
                    SUM(revenue) OVER (ORDER BY revenue DESC, "productName" ROWS UNBOUNDED PRECEDING) AS cumulative
                  FROM sold
                )
                SELECT "productId", "productName", "categoryName", quantity, revenue, cost,
                  (revenue - cost)::numeric AS "grossProfit",
                  CASE WHEN revenue > 0 THEN ROUND(((revenue - cost) / revenue * 100)::numeric, 2)::numeric ELSE 0 END AS "marginPercent",
                  ROUND((revenue / NULLIF(total_revenue, 0) * 100)::numeric, 2)::numeric AS "sharePercent",
                  ROUND((cumulative / NULLIF(total_revenue, 0) * 100)::numeric, 2)::numeric AS "cumulativePercent",
                  CASE WHEN cumulative - revenue < total_revenue * 0.80 THEN 'A'
                       WHEN cumulative - revenue < total_revenue * 0.95 THEN 'B' ELSE 'C' END AS classe
                FROM ranked ORDER BY revenue DESC, "productName\"""")
            .param("inicio", inicio).param("fim", fim).query(CurvaAbcResponse.Item.class).list();
    }

    /** Vendas, custo e estoque por produto ativo no período; os de maior cobertura (ou parados) primeiro. */
    List<GiroResponse.Item> giro(String inicio, String fim) {
        return jdbc.sql("""
                WITH sold AS (
                  SELECT i.product_id, SUM(i.quantity - i.returned_quantity) AS quantity, SUM(i.unit_cost * (i.quantity - i.returned_quantity)) AS cost
                  FROM sale_items i JOIN sales s ON s.id = i.sale_id
                  WHERE s.status <> 'cancelled'
                    AND (s.sold_at AT TIME ZONE 'America/Fortaleza')::date BETWEEN CAST(:inicio AS date) AND CAST(:fim AS date)
                  GROUP BY i.product_id
                ), stock AS (
                  SELECT product_id, SUM(quantity) AS quantity, SUM(quantity * unit_cost) AS value
                  FROM lots WHERE status <> 'discarded' AND quantity > 0 GROUP BY product_id
                )
                SELECT p.id::text AS "productId", p.name AS "productName", c.name AS "categoryName",
                  COALESCE(sold.quantity, 0)::int AS "soldQuantity", COALESCE(stock.quantity, 0)::int AS "stockQuantity",
                  COALESCE(stock.value, 0)::numeric AS "stockValue",
                  CASE WHEN COALESCE(stock.value, 0) > 0 THEN ROUND((COALESCE(sold.cost, 0) / stock.value)::numeric, 2)::numeric ELSE NULL END AS turnover,
                  CASE WHEN COALESCE(sold.quantity, 0) > 0
                    THEN ROUND((COALESCE(stock.quantity, 0) / (sold.quantity::numeric / (CAST(:fim AS date) - CAST(:inicio AS date) + 1)))::numeric, 0)::int
                    ELSE NULL END AS "coverageDays"
                FROM products p JOIN categories c ON c.id = p.category_id
                LEFT JOIN sold ON sold.product_id = p.id
                LEFT JOIN stock ON stock.product_id = p.id
                WHERE p.active AND (sold.quantity IS NOT NULL OR stock.quantity IS NOT NULL)
                ORDER BY "coverageDays" DESC NULLS FIRST, "stockValue" DESC""")
            .param("inicio", inicio).param("fim", fim).query(GiroResponse.Item.class).list();
    }

    /** Estoque válido a custo e a preço de venda, por categoria. */
    List<ValorDoEstoqueResponse.Categoria> valorDoEstoquePorCategoria() {
        return jdbc.sql("""
                SELECT c.name AS "categoryName", COUNT(DISTINCT p.id)::int AS products, COALESCE(SUM(l.quantity), 0)::int AS units,
                  COALESCE(SUM(l.quantity * l.unit_cost), 0)::numeric AS "costValue",
                  COALESCE(SUM(l.quantity * p.sale_price), 0)::numeric AS "saleValue",
                  COALESCE(SUM(l.quantity * l.unit_cost) FILTER (WHERE l.expiration_date < CURRENT_DATE), 0)::numeric AS "expiredValue"
                FROM lots l JOIN products p ON p.id = l.product_id JOIN categories c ON c.id = p.category_id
                WHERE l.status <> 'discarded' AND l.quantity > 0
                GROUP BY c.name ORDER BY "costValue" DESC""")
            .query(ValorDoEstoqueResponse.Categoria.class).list();
    }

    /** Vendas por dia no período (todos os dias aparecem, mesmo sem venda). */
    List<VendasPorDiaResponse.Dia> vendasPorDia(String inicio, String fim) {
        return jdbc.sql("""
                WITH d AS (SELECT generate_series(CAST(:inicio AS date), CAST(:fim AS date), INTERVAL '1 day')::date AS day)
                SELECT d.day::text AS day, COUNT(s.id)::int AS count, COALESCE(SUM(s.total), 0)::numeric AS total,
                  COALESCE(SUM(s.cost_total), 0)::numeric AS cost, COALESCE(SUM(s.total - s.cost_total), 0)::numeric AS "grossProfit",
                  COALESCE(SUM(s.discount_total), 0)::numeric AS discounts
                FROM d LEFT JOIN sales s ON (s.sold_at AT TIME ZONE 'America/Fortaleza')::date = d.day AND s.status <> 'cancelled'
                GROUP BY d.day ORDER BY d.day""")
            .param("inicio", inicio).param("fim", fim).query(VendasPorDiaResponse.Dia.class).list();
    }

    List<VendasPorDiaResponse.Forma> vendasPorForma(String inicio, String fim) {
        return jdbc.sql("""
                SELECT p.method, COUNT(DISTINCT s.id)::int AS count, COALESCE(SUM(p.amount), 0)::numeric AS amount
                FROM sales s JOIN sale_payments p ON p.sale_id = s.id
                WHERE s.status <> 'cancelled'
                  AND (s.sold_at AT TIME ZONE 'America/Fortaleza')::date BETWEEN CAST(:inicio AS date) AND CAST(:fim AS date)
                GROUP BY p.method ORDER BY amount DESC""")
            .param("inicio", inicio).param("fim", fim).query(VendasPorDiaResponse.Forma.class).list();
    }

    /** Perdas de estoque no período, da mais recente para a mais antiga. */
    List<PerdasResponse.Item> perdas(String inicio, String fim) {
        return jdbc.sql("""
                SELECT m.moved_at AS "movedAt", p.name AS "productName", l.lot_number AS "lotNumber",
                  -m.quantity_delta AS quantity, (-m.quantity_delta * m.unit_cost)::numeric AS value,
                  m.loss_reason AS "lossReason", m.reason, u.name AS "userName"
                FROM movements m JOIN lots l ON l.id = m.lot_id JOIN products p ON p.id = l.product_id JOIN users u ON u.id = m.user_id
                WHERE m.type = 'loss'
                  AND (m.moved_at AT TIME ZONE 'America/Fortaleza')::date BETWEEN CAST(:inicio AS date) AND CAST(:fim AS date)
                ORDER BY m.moved_at DESC""")
            .param("inicio", inicio).param("fim", fim).query(PerdasResponse.Item.class).list();
    }

    /** Lotes vencidos ou a vencer nos próximos N dias. */
    List<AVencerResponse> aVencer(int dias) {
        return jdbc.sql("""
                SELECT l.id::text AS "lotId", p.id::text AS "productId", p.name AS "productName", l.lot_number AS "lotNumber",
                  l.expiration_date::text AS "expirationDate", (l.expiration_date - CURRENT_DATE) AS "daysToExpire",
                  l.quantity, (l.quantity * l.unit_cost)::numeric AS "costValue", (l.quantity * p.sale_price)::numeric AS "saleValue"
                FROM lots l JOIN products p ON p.id = l.product_id
                WHERE l.status <> 'discarded' AND l.quantity > 0 AND l.expiration_date <= CURRENT_DATE + :dias
                ORDER BY l.expiration_date""")
            .param("dias", dias).query(AVencerResponse.class).list();
    }
}
