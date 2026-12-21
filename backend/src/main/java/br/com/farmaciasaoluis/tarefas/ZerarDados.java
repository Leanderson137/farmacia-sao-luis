package br.com.farmaciasaoluis.tarefas;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.farmaciasaoluis.auditoria.AuditoriaService;
import tools.jackson.databind.json.JsonMapper;

/**
 * Zera os dados de uso para começar de verdade: apaga vendas, estoque (lotes e movimentações), compras,
 * notas, financeiro, inventários, alertas, receitas, campanhas e o histórico de auditoria.
 * Os produtos continuam cadastrados, mas TODOS ficam inativos: cada um volta a ficar ativo sozinho na
 * primeira entrada de estoque (nota fiscal em Compras, entrada manual ou importação por planilha).
 *
 * Fica como está: tabelas da ANVISA/CMED importadas, produtos, categorias, configurações da farmácia,
 * formas de pagamento, plano de contas e contas financeiras (sem os lançamentos).
 *
 *   npm run tarefa -- zerarDados                            mostra o que será apagado (não apaga nada)
 *   npm run tarefa -- zerarDados --yes                      apaga, incluindo clientes e fornecedores
 *   npm run tarefa -- zerarDados --yes --manter-cadastros   apaga, mas mantém clientes, fornecedores e gastos fixos
 *
 * Antes de apagar, grava uma cópia de tudo em backend/backups/antes-de-zerar-AAAA-MM-DD-HHMM.json.
 */
@Component
public class ZerarDados {

    private static final List<String> USAGE_TABLES = List.of(
        "sale_payments", "sale_return_items", "sale_returns", "sale_items", "prescriptions", "fiscal_documents", "sales",
        "receivables", "payables", "financial_transactions",
        "goods_receipt_items", "goods_receipts", "purchase_order_items", "purchase_orders", "supplier_return_items", "supplier_returns",
        "inventory_count_items", "inventory_counts", "alerts", "movements", "lots", "sales_campaigns",
        "cash_movements", "cash_sessions", "cash_registers", "audit_log");
    private static final List<String> REGISTRATION_TABLES = List.of("customers", "suppliers", "recurring_expenses");

    private final JdbcClient jdbc;
    private final AuditoriaService auditoria;
    private final TransactionTemplate transacao;
    private final JsonMapper json;

    public ZerarDados(JdbcClient jdbc, AuditoriaService auditoria, TransactionTemplate transacao, JsonMapper json) {
        this.jdbc = jdbc;
        this.auditoria = auditoria;
        this.transacao = transacao;
        this.json = json;
    }

    /** As linhas da consulta, com datas em texto (para a cópia de segurança ficar legível). */
    private List<Map<String, Object>> linhas(String sql) {
        List<Map<String, Object>> linhas = jdbc.sql(sql).query().listOfRows();
        for (Map<String, Object> linha : linhas) {
            linha.replaceAll((coluna, valor) -> valor instanceof java.sql.Timestamp t ? t.toInstant().toString()
                : valor instanceof java.sql.Date d ? d.toString()
                : valor instanceof org.postgresql.util.PGobject o ? o.getValue()
                : valor instanceof UUID u ? u.toString() : valor);
        }
        return linhas;
    }

    public int run(boolean yes, boolean keepRegistrations) {
        List<String> all = new ArrayList<>(USAGE_TABLES);
        all.addAll(REGISTRATION_TABLES);
        Set<String> present = new HashSet<>(jdbc.sql("SELECT table_name FROM information_schema.tables WHERE table_schema = 'public'")
            .query(String.class).list());
        present.retainAll(all);
        List<String> tables = new ArrayList<>(USAGE_TABLES);
        if (!keepRegistrations) tables.addAll(REGISTRATION_TABLES);
        tables.removeIf(t -> !present.contains(t));

        Map<String, Long> counts = new LinkedHashMap<>();
        for (String table : tables) counts.put(table, jdbc.sql("SELECT COUNT(*) FROM " + table).query(Long.class).single());
        long totalDeProdutos = jdbc.sql("SELECT COUNT(*) FROM products").query(Long.class).single();
        NumberFormat number = NumberFormat.getIntegerInstance(Locale.forLanguageTag("pt-BR"));

        System.out.println("\nSerá apagado:");
        String[][] labels = {
            {"sales", "Vendas"}, {"lots", "Lotes de estoque"}, {"movements", "Movimentações de estoque"},
            {"goods_receipts", "Notas de entrada (compras)"}, {"purchase_orders", "Pedidos de compra"},
            {"financial_transactions", "Lançamentos financeiros"}, {"payables", "Contas a pagar"}, {"receivables", "Contas a receber"},
            {"inventory_counts", "Inventários"}, {"alerts", "Alertas"}, {"sales_campaigns", "Campanhas de desconto"},
            {"audit_log", "Registros de auditoria"}, {"customers", "Clientes"}, {"suppliers", "Fornecedores"}, {"recurring_expenses", "Gastos fixos"}
        };
        for (String[] label : labels) {
            if (counts.containsKey(label[0])) {
                String padded = (label[1] + ".".repeat(34)).substring(0, Math.max(34, label[1].length()));
                System.out.println("  " + padded + " " + number.format(counts.get(label[0])));
            }
        }
        long active = jdbc.sql("SELECT COUNT(*) FROM products WHERE active").query(Long.class).single();
        System.out.println("\nProdutos: " + number.format(totalDeProdutos) + " continuam cadastrados; "
            + number.format(active) + " ativos passam a inativos.");
        System.out.println("Cada produto volta a ficar ativo na primeira entrada de estoque (nota em Compras, entrada manual ou planilha).");
        if (keepRegistrations) System.out.println("Clientes, fornecedores e gastos fixos serão mantidos (--manter-cadastros).");

        if (!yes) {
            System.out.println("\nNada foi apagado. Para apagar de verdade, rode:\n  npm run tarefa -- zerarDados --yes\n"
                + "ou, para manter clientes e fornecedores:\n  npm run tarefa -- zerarDados --yes --manter-cadastros\n");
            return 0;
        }

        // Cópia de segurança antes de apagar.
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm"));
        Path dir = Path.of("backups").toAbsolutePath();
        Path file = dir.resolve("antes-de-zerar-" + stamp + ".json");
        try {
            Files.createDirectories(dir);
            try (Writer out = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                out.write("{\"criadoEm\":\"" + Instant.now() + "\",\"produtosAtivos\":");
                out.write(json.writeValueAsString(linhas("SELECT id, active, last_cost FROM products WHERE active OR last_cost <> 0")));
                for (String table : tables) {
                    out.write("," + json.writeValueAsString(table) + ":");
                    out.write(json.writeValueAsString(linhas("SELECT * FROM " + table)));
                }
                out.write("}");
            }
        } catch (IOException e) {
            throw new IllegalStateException("não foi possível gravar a cópia de segurança (" + e.getMessage() + "). Nada foi apagado.");
        }
        System.out.println("\nCópia de segurança gravada em " + file);

        UUID operador = jdbc.sql("SELECT id FROM users WHERE active ORDER BY created_at LIMIT 1").query(UUID.class).optional().orElse(null);
        transacao.executeWithoutResult(estado -> {
            jdbc.sql("TRUNCATE " + String.join(", ", tables) + " RESTART IDENTITY CASCADE").update();
            jdbc.sql("UPDATE products SET active = FALSE, last_cost = 0, updated_at = NOW()").update();
            if (operador != null) {
                Map<String, Object> registro = new LinkedHashMap<>();
                registro.put("apagado", counts);
                registro.put("produtosInativados", active);
                registro.put("manteveClientesEFornecedores", keepRegistrations);
                registro.put("copia", file.getFileName().toString());
                auditoria.registrar(operador, "data_reset", "database", null, null, registro);
            }
        });
        System.out.println("Pronto: dados apagados e todos os produtos inativos. A numeração de vendas, notas e pedidos recomeça do 1.\n");
        return 0;
    }
}
