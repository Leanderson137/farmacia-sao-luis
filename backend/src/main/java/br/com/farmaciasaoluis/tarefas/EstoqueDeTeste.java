package br.com.farmaciasaoluis.tarefas;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.farmaciasaoluis.auditoria.AuditoriaService;
import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.comum.util.Dinheiro;
import br.com.farmaciasaoluis.estoque.Estoque;

/**
 * Estoque de teste: lança um estoque variado, com produtos reais da tabela da ANVISA (códigos de barras de
 * verdade, que bipam no caixa), para testar vendas, alertas, relatórios e financeiro.
 *
 *   npm run tarefa -- estoqueTeste             lança o estoque de teste (uns 640 produtos, 1 a 3 lotes cada)
 *   npm run tarefa -- estoqueTeste --remover   zera os lotes de teste e volta esses produtos para inativos
 *
 * Como o estoque é montado (sempre igual para o mesmo banco, porque os sorteios usam o id do produto):
 *  - produtos de varejo de todas as categorias (analgésicos, antigripais, vitaminas, dermatológicos,
 *    cardiovasculares, diabetes, controlados, antibióticos...), sem embalagens hospitalares nem injetáveis;
 *  - quantidades variadas: a maioria entre 20 e 40; uns 20% abaixo do mínimo; remédios caros em menor quantidade;
 *  - validades variadas: a maioria de 8 a 30 meses; uns 8% vencendo em até 60 dias, 4% em até 15 dias
 *    e 3% já vencidos, para aparecer nos alertas e na aba Validade;
 *  - custo de 55% a 80% do preço de venda, para dar margens realistas.
 * Os lotes começam com "T-" e entram como "Entrada manual" com o motivo "Estoque de teste".
 */
@Component
public class EstoqueDeTeste {

    private static final int BATCH = 200;
    private static final String REASON = "Estoque de teste";
    private static final String PREFIX = "T-";

    /** Quantos produtos de cada categoria, pensando numa farmácia de bairro. */
    private static final Map<String, Integer> QUOTAS = new LinkedHashMap<>();

    static {
        Object[] pairs = {
            "Analgésicos e antitérmicos", 55, "Antigripais e descongestionantes", 40, "Anti-inflamatórios", 40,
            "Gastrointestinais", 50, "Vitaminas e suplementos", 50, "Dermatológicos", 40, "Antialérgicos", 30,
            "Respiratórios", 25, "Oftalmológicos e otológicos", 20, "Cardiovasculares", 60, "Diabetes", 35,
            "Sistema nervoso", 40, "Controlados", 20, "Antibióticos", 30, "Anti-infecciosos", 15, "Músculo-esquelético", 20,
            "Geniturinários e hormônios sexuais", 25, "Hormônios", 15, "Antiparasitários", 15, "Sangue e coagulação", 10,
            "Diagnóstico", 5, "Outros medicamentos", 5
        };
        for (int i = 0; i < pairs.length; i += 2) QUOTAS.put((String) pairs[i], (Integer) pairs[i + 1]);
    }

    /** Um produto sorteado para o estoque de teste. */
    record Produto(String id, String name, BigDecimal salePrice) {
    }

    /** Um lote de teste com saldo. */
    record Lote(String id, Integer quantity) {
    }

    private final JdbcClient jdbc;
    private final Estoque estoque;
    private final AuditoriaService auditoria;
    private final TransactionTemplate transacao;

    public EstoqueDeTeste(JdbcClient jdbc, Estoque estoque, AuditoriaService auditoria, TransactionTemplate transacao) {
        this.jdbc = jdbc;
        this.estoque = estoque;
        this.auditoria = auditoria;
        this.transacao = transacao;
    }

    /** Número de 0 a 1 derivado do id do produto: o mesmo produto gera sempre os mesmos valores. */
    static double seeded(String id, int salt) {
        int hash = (int) 2166136261L ^ salt;
        for (int i = 0; i < id.length(); i++) hash = (hash ^ id.charAt(i)) * 16777619;
        return (Integer.toUnsignedLong(hash) % 100000) / 100000.0;
    }

    static int pick(String id, int salt, int min, int max) {
        return min + (int) Math.floor(seeded(id, salt) * (max - min + 1));
    }

    private static String addDays(int days) {
        return LocalDate.now(Datas.FUSO).plusDays(days).toString();
    }

    private String operatorId() {
        return jdbc.sql("SELECT id::text FROM users WHERE active ORDER BY created_at LIMIT 1").query(String.class).optional()
            .orElseThrow(() -> new IllegalStateException("Nenhum usuário no banco. Inicie o sistema uma vez (npm run dev) antes de rodar esta tarefa."));
    }

    /** Quantidade de um lote: maioria normal, parte abaixo do mínimo, alguns com bastante estoque. */
    static int quantityFor(String id, int salt, double price) {
        double r = seeded(id, salt);
        double scale = price > 40 ? 0.6 : 1;
        java.util.function.BiFunction<Integer, Integer, Integer> q = (min, max) -> Math.max(1, (int) Math.round(pick(id, salt + 1, min, max) * scale));
        if (r < 0.05) return pick(id, salt + 1, 1, 4);
        if (r < 0.25) return pick(id, salt + 1, 5, 15);
        if (r < 0.9) return Math.max(20, q.apply(20, 40));
        return q.apply(41, 80);
    }

    /** Dias até a validade: maioria longa, parte perto de vencer, alguns vencidos. */
    static int daysFor(String id, int salt) {
        double r = seeded(id, salt);
        if (r < 0.03) return -pick(id, salt + 1, 1, 40);
        if (r < 0.07) return pick(id, salt + 1, 1, 15);
        if (r < 0.15) return pick(id, salt + 1, 16, 60);
        if (r < 0.3) return pick(id, salt + 1, 61, 180);
        return pick(id, salt + 1, 240, 900);
    }

    public void lancar() {
        String userId = operatorId();
        if (jdbc.sql("SELECT COUNT(*) FROM lots WHERE lot_number LIKE '" + PREFIX + "%' AND quantity > 0").query(Long.class).single() > 0) {
            System.out.println("O estoque de teste já foi lançado. Para lançar de novo, rode antes: npm run tarefa -- estoqueTeste --remover");
            return;
        }
        List<Produto> chosen = new ArrayList<>();
        for (Map.Entry<String, Integer> quota : QUOTAS.entrySet()) {
            // Produtos de varejo com código de barras real e preço; ordem "aleatória" estável pelo hash do id.
            chosen.addAll(jdbc.sql("""
                SELECT p.id::text AS id, p.name, p.sale_price AS sale_price
                FROM products p JOIN categories c ON c.id = p.category_id
                WHERE c.name = :categoria AND p.barcode ~ '^[0-9]{13}$' AND p.sale_price BETWEEN 3 AND 80
                  AND p.name !~* '(\\mAMP\\M|\\mFA\\M|\\mBOLS|SER PREENC|HOSP|\\mINJ|\\mSOL INJ|FR-AMP|BOLSA)'
                ORDER BY md5(p.id::text) LIMIT :quantos""").param("categoria", quota.getKey()).param("quantos", quota.getValue())
                .query(Produto.class).list());
        }
        if (chosen.isEmpty()) {
            System.out.println("Nenhum produto da tabela da ANVISA encontrado. Importe a tabela e use \"Cadastrar todos\" antes.");
            return;
        }
        System.out.println("Lançando estoque de teste em " + chosen.size() + " produtos de " + QUOTAS.size() + " categorias...");
        String stamp = LocalDate.now(Datas.FUSO).toString().replace("-", "").substring(2);
        long[] stats = new long[5]; // lots, units, belowMinimum, expiringSoon, expired
        BigDecimal[] value = {BigDecimal.ZERO};
        for (int start = 0; start < chosen.size(); start += BATCH) {
            List<Produto> batch = chosen.subList(start, Math.min(start + BATCH, chosen.size()));
            transacao.executeWithoutResult(estado -> {
                for (Produto product : batch) {
                    String id = product.id();
                    double price = product.salePrice().doubleValue();
                    int lotCount = seeded(id, 10) < 0.55 ? 1 : seeded(id, 10) < 0.85 ? 2 : 3;
                    int productUnits = 0;
                    for (int n = 0; n < lotCount; n++) {
                        int salt = 100 + n * 10;
                        // O primeiro lote leva as situações especiais (vencido, perto de vencer); os outros são normais.
                        int days = n == 0 ? daysFor(id, salt) : pick(id, salt + 2, 300, 900);
                        int quantity = n == 0 ? quantityFor(id, salt + 4, price) : pick(id, salt + 5, 3, price > 40 ? 8 : 15);
                        BigDecimal unitCost = Dinheiro.reais(Math.max(1, Math.round(price * (0.55 + seeded(id, salt + 6) * 0.25) * 100)));
                        // A data entra no número do lote: dá para remover e lançar de novo outro dia sem conflito de validade.
                        String lotNumber = PREFIX + stamp + "-" + id.substring(0, 5).toUpperCase(Locale.ROOT) + (char) ('A' + n);
                        estoque.darEntrada(new Estoque.EntradaEmLote(id, lotNumber, addDays(days - 730), addDays(days),
                            quantity, unitCost, userId, "entry", null, null, "manual", null, REASON));
                        stats[0]++;
                        stats[1] += quantity;
                        value[0] = value[0].add(Dinheiro.vezes(unitCost, quantity));
                        productUnits += quantity;
                        if (n == 0 && days < 0) stats[4]++;
                        else if (n == 0 && days <= 60) stats[3]++;
                    }
                    if (productUnits < 20) stats[2]++;
                }
            });
            System.out.println("  " + Math.min(start + BATCH, chosen.size()) + " de " + chosen.size());
        }
        // Marca os lotes vencidos e cria os alertas de validade, como o sistema faz todo dia.
        estoque.verificarValidades();
        Map<String, Object> registro = new LinkedHashMap<>();
        registro.put("products", chosen.size());
        registro.put("lots", stats[0]);
        registro.put("units", stats[1]);
        registro.put("belowMinimum", stats[2]);
        registro.put("expiringSoon", stats[3]);
        registro.put("expired", stats[4]);
        registro.put("value", value[0]);
        auditoria.registrar(UUID.fromString(userId), "test_stock", "lot", null, null, registro);
        NumberFormat inteiro = NumberFormat.getIntegerInstance(Locale.forLanguageTag("pt-BR"));
        NumberFormat dinheiro = NumberFormat.getNumberInstance(Locale.forLanguageTag("pt-BR"));
        dinheiro.setMinimumFractionDigits(2);
        dinheiro.setMaximumFractionDigits(2);
        System.out.println("Pronto: " + chosen.size() + " produtos ativados, " + stats[0] + " lotes, " + inteiro.format(stats[1]) + " unidades, R$ "
            + dinheiro.format(value[0]) + " a custo.");
        System.out.println(stats[2] + " produtos abaixo do mínimo, " + stats[3] + " com lote vencendo em até 60 dias e " + stats[4] + " com lote vencido.");
    }

    public void remover() {
        String userId = operatorId();
        List<Lote> lots = jdbc.sql("SELECT id::text AS id, quantity FROM lots WHERE (lot_number LIKE '" + PREFIX + "%' OR lot_number LIKE 'TESTE-%') AND quantity > 0")
            .query(Lote.class).list();
        List<String> products = jdbc.sql("SELECT DISTINCT product_id::text FROM lots WHERE lot_number LIKE '" + PREFIX + "%' OR lot_number LIKE 'TESTE-%'")
            .query(String.class).list();
        if (lots.isEmpty() && products.isEmpty()) {
            System.out.println("Não há estoque de teste para remover.");
            return;
        }
        System.out.println("Zerando " + lots.size() + " lotes de teste...");
        for (int start = 0; start < lots.size(); start += BATCH) {
            List<Lote> batch = lots.subList(start, Math.min(start + BATCH, lots.size()));
            transacao.executeWithoutResult(estado -> {
                for (Lote lot : batch) {
                    estoque.alterarSaldo(Estoque.AlteracaoDeSaldo.de(lot.id(), -lot.quantity(), "adjustment", userId)
                        .comObservacao("Remoção do estoque de teste").comOrigem("manual", null));
                }
            });
        }
        // Os produtos ativados só pelo teste voltam a ficar inativos (os que tiveram entrada de verdade continuam ativos).
        int deactivated = jdbc.sql("""
            UPDATE products p SET active = FALSE, updated_at = NOW()
            WHERE p.id = ANY(CAST(string_to_array(:produtos, ',') AS uuid[]))
              AND NOT EXISTS (SELECT 1 FROM lots l WHERE l.product_id = p.id AND l.lot_number NOT LIKE 'T-%' AND l.lot_number NOT LIKE 'TESTE-%')""")
            .param("produtos", String.join(",", products)).update();
        Map<String, Object> registro = new LinkedHashMap<>();
        registro.put("lots", lots.size());
        registro.put("deactivated", deactivated);
        auditoria.registrar(UUID.fromString(userId), "test_stock_removed", "lot", null, null, registro);
        System.out.println("Pronto: estoque de teste zerado e " + deactivated + " produtos voltaram a ficar inativos.");
    }
}
