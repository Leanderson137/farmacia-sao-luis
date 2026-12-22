package br.com.farmaciasaoluis.produtos.cadastro;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;
import org.springframework.data.jpa.repository.Query;

import br.com.farmaciasaoluis.estoque.Estoque;
import br.com.farmaciasaoluis.produtos.cadastro.dto.LoteDoProdutoResponse;
import br.com.farmaciasaoluis.produtos.cadastro.dto.ProdutoResponse;
import br.com.farmaciasaoluis.produtos.cadastro.dto.ProdutosResumoResponse;
import br.com.farmaciasaoluis.produtos.cadastro.dto.ProdutosSituacoesResponse;

/**
 * Acesso aos produtos. Gravar usa a ProdutoEntity; as consultas das telas juntam o cadastro com a categoria
 * e com o saldo e a validade calculados dos lotes, por isso são escritas em SQL e devolvem os Responses prontos.
 *
 * <p>Filtros das consultas (null = não filtra):
 * busca (código exato ou palavras do nome), palavras (a busca sem acentos, separada por espaço),
 * categoria, ativo ("true"/"false") e situacao (low, out, expiring, expired, controlled).
 */
public interface ProdutoRepository extends JpaRepository<ProdutoEntity, UUID> {

    /** Produto com a categoria e o resumo dos lotes (saldo, valor parado, próxima validade). */
    String PRODUTO = """
        SELECT p.id::text AS id, p.name, p.active_ingredient AS "activeIngredient", p.concentration,
          p.presentation, p.manufacturer, p.sku, p.barcode, p.category_id::text AS "categoryId",
          c.name AS "categoryName", p.unit_of_measure AS "unitOfMeasure",
          p.last_cost::numeric AS "lastCost", p.sale_price::numeric AS "salePrice", p.pmc::numeric AS pmc,
          p.minimum_stock AS "minimumStock", p.alert_days_before_expiry AS "alertDaysBeforeExpiry",
          p.anvisa_registration AS "anvisaRegistration", p.drug_type AS "drugType", p.tarja,
          p.control_list AS "controlList", p.requires_prescription AS "requiresPrescription",
          p.retains_prescription AS "retainsPrescription", p.ncm, p.cest, p.tax_origin::int AS "taxOrigin",
          p.active, p.created_at AS "createdAt", p.updated_at AS "updatedAt",
          COALESCE(s.available_quantity, 0)::int AS "availableQuantity",
          COALESCE(s.expired_quantity, 0)::int AS "expiredQuantity",
          COALESCE(s.stock_value, 0)::numeric AS "stockValue",
          COALESCE(s.average_cost, 0)::numeric AS "averageCost",
          s.next_expiration AS "nextExpiration",
          COALESCE(s.lot_count, 0)::int AS "lotCount"
        FROM products p
        JOIN categories c ON c.id = p.category_id
        LEFT JOIN LATERAL (
          SELECT
            SUM(l.quantity) FILTER (WHERE l.expiration_date >= CURRENT_DATE) AS available_quantity,
            SUM(l.quantity) FILTER (WHERE l.expiration_date < CURRENT_DATE) AS expired_quantity,
            SUM(l.quantity * l.unit_cost) AS stock_value,
            CASE WHEN SUM(l.quantity) > 0 THEN SUM(l.quantity * l.unit_cost) / SUM(l.quantity) END AS average_cost,
            MIN(l.expiration_date) FILTER (WHERE l.expiration_date >= CURRENT_DATE AND l.quantity > 0)::text AS next_expiration,
            COUNT(*) FILTER (WHERE l.quantity > 0) AS lot_count
          FROM lots l
          WHERE l.product_id = p.id AND l.status <> 'discarded' AND l.quantity > 0
        ) s ON TRUE
        """;

    /** Nome, princípio ativo e fabricante em minúsculas e sem acentos, para a busca por palavras. */
    String TEXTO_DE_BUSCA = "translate(lower(p.name || ' ' || COALESCE(p.active_ingredient, '') || ' ' || COALESCE(p.manufacturer, '')), "
        + "'áàâãäéèêëíìîïóòôõöúùûüç', 'aaaaaeeeeiiiiooooouuuuc')";

    /** Produto "com que a farmácia trabalha": já teve algum lote (os da tabela da ANVISA nunca comprados não contam). */
    String JA_TEVE_LOTE = "EXISTS (SELECT 1 FROM lots lw WHERE lw.product_id = p.id)";

    /** Filtros sobre o cadastro (p). */
    String FILTROS = """
        WHERE (CAST(:busca AS text) IS NULL OR p.barcode = CAST(:busca AS text) OR p.sku = CAST(:busca AS text)
            OR NOT EXISTS (SELECT 1 FROM unnest(string_to_array(CAST(:palavras AS text), ' ')) palavra
                           WHERE\s""" + TEXTO_DE_BUSCA + """
         NOT LIKE '%' || palavra || '%'))
          AND (CAST(:categoria AS text) IS NULL OR p.category_id = CAST(:categoria AS uuid))
          AND (CAST(:ativo AS text) IS NULL OR p.active = CAST(:ativo AS boolean))
          AND (COALESCE(CAST(:situacao AS text), '') <> 'controlled' OR p.control_list IS NOT NULL)
          AND (COALESCE(CAST(:situacao AS text), '') NOT IN ('low', 'out') OR\s""" + JA_TEVE_LOTE + """
        )
        """;

    /** Vence em breve: a próxima validade está dentro dos dias de alerta do produto. */
    String VENCE_EM_BREVE = "x.\"nextExpiration\" IS NOT NULL AND x.\"nextExpiration\"::date <= CURRENT_DATE + x.\"alertDaysBeforeExpiry\"";

    /** Filtros sobre o saldo calculado (x). */
    String FILTROS_DO_SALDO = """
        WHERE CASE COALESCE(CAST(:situacao AS text), '')
            WHEN 'low' THEN x."availableQuantity" <= x."minimumStock"
            WHEN 'out' THEN x."availableQuantity" = 0
            WHEN 'expiring' THEN\s""" + VENCE_EM_BREVE + """

            WHEN 'expired' THEN x."expiredQuantity" > 0
            ELSE TRUE
          END
        """;

    /**
     * Lista de produtos, uma página por vez. Com busca, vêm primeiro o código exato e os nomes que começam
     * pela primeira palavra. ordem: stock (com estoque primeiro), level (mais perto do mínimo primeiro),
     * expiry (vence antes primeiro), value (maior valor parado primeiro); sempre desempata pelo nome.
     */
    @NativeQuery("SELECT x.* FROM (" + PRODUTO + FILTROS + ") x " + FILTROS_DO_SALDO + """
        ORDER BY
          CASE WHEN CAST(:busca AS text) IS NOT NULL THEN (x.barcode = CAST(:busca AS text) OR x.sku = CAST(:busca AS text)) END DESC,
          CASE WHEN CAST(:inicio AS text) IS NOT NULL
            THEN translate(lower(x.name), 'áàâãäéèêëíìîïóòôõöúùûüç', 'aaaaaeeeeiiiiooooouuuuc') LIKE CAST(:inicio AS text) END DESC,
          CASE WHEN :ordem = 'stock' THEN x."availableQuantity" > 0 END DESC,
          CASE WHEN :ordem = 'level' THEN x."lotCount" > 0 OR x."availableQuantity" > 0 END DESC,
          CASE WHEN :ordem = 'level' THEN x."availableQuantity"::numeric / GREATEST(x."minimumStock", 1) END ASC,
          CASE WHEN :ordem = 'expiry' THEN x."nextExpiration" END ASC NULLS LAST,
          CASE WHEN :ordem = 'value' THEN x."stockValue" END DESC,
          x.name, x.sku
        LIMIT :limite OFFSET :pular
        """)
    List<ProdutoResponse> listar(String busca, String palavras, String categoria, String ativo, String situacao,
                                 String inicio, String ordem, long limite, long pular);

    /** Totais da lista filtrada: quantos produtos, unidades válidas e valor a custo. */
    @NativeQuery("""
        SELECT COUNT(*)::int AS count, COALESCE(SUM(x."availableQuantity"), 0)::int AS units,
          COALESCE(SUM(x."stockValue"), 0)::numeric AS value
        FROM (""" + PRODUTO + FILTROS + ") x " + FILTROS_DO_SALDO)
    ProdutosResumoResponse resumir(String busca, String palavras, String categoria, String ativo, String situacao);

    /** Quantos produtos há em cada situação (respeita a busca e a categoria). */
    @NativeQuery("""
        SELECT
          COUNT(*) FILTER (WHERE x.active)::int AS "all",
          COUNT(*) FILTER (WHERE x.active AND x.worked AND x."availableQuantity" <= x."minimumStock")::int AS low,
          COUNT(*) FILTER (WHERE x.active AND\s""" + VENCE_EM_BREVE + """
        )::int AS expiring,
          COUNT(*) FILTER (WHERE x.active AND x."expiredQuantity" > 0)::int AS expired,
          COUNT(*) FILTER (WHERE x.active AND x.worked AND x."availableQuantity" = 0)::int AS out,
          COUNT(*) FILTER (WHERE x.active AND x."controlList" IS NOT NULL)::int AS controlled,
          COUNT(*) FILTER (WHERE NOT x.active)::int AS inactive,
          COALESCE(SUM(x."availableQuantity") FILTER (WHERE x.active), 0)::int AS units,
          COALESCE(SUM(x."stockValue") FILTER (WHERE x.active), 0)::numeric AS value,
          COALESCE(SUM(x."availableQuantity" * x."salePrice") FILTER (WHERE x.active), 0)::numeric AS "saleValue"
        FROM (SELECT q.*, EXISTS (SELECT 1 FROM lots lw WHERE lw.product_id = q.id::uuid) AS worked
              FROM (""" + PRODUTO + FILTROS + ") q) x")
    ProdutosSituacoesResponse contarSituacoes(String busca, String palavras, String categoria, String ativo, String situacao);

    @NativeQuery(PRODUTO + " WHERE p.id = CAST(:id AS uuid)")
    Optional<ProdutoResponse> buscar(String id);

    @NativeQuery(PRODUTO + " WHERE p.barcode = :codigo OR p.sku = :codigo")
    Optional<ProdutoResponse> buscarPorCodigo(String codigo);

    /** Lotes do produto: os que ainda têm saldo primeiro, por validade. */
    @NativeQuery("""
        SELECT l.id::text AS id, l.lot_number AS "lotNumber", l.manufacture_date::text AS "manufactureDate",
          l.expiration_date::text AS "expirationDate", l.quantity, l.unit_cost::numeric AS "unitCost",
         \s""" + Estoque.SITUACAO_DO_LOTE + """
         AS status, l.received_at AS "receivedAt",
          s.trade_name AS "supplierName", s.legal_name AS "supplierLegalName"
        FROM lots l JOIN products p ON p.id = l.product_id
        LEFT JOIN suppliers s ON s.id = l.supplier_id
        WHERE l.product_id = CAST(:id AS uuid)
        ORDER BY (l.quantity = 0), l.expiration_date
        """)
    List<LoteDoProdutoResponse> lotes(String id);

    /** Toda entrada no estoque ativa o produto e guarda o último custo. */
    @Modifying(flushAutomatically = true)
    @NativeQuery("UPDATE products SET last_cost = :custo, active = TRUE, updated_at = NOW() WHERE id = :id")
    int ativarComCusto(UUID id, BigDecimal custo);

    /** Insere produtos a partir de uma lista JSON com as colunas da tabela products (cadastro em massa pela tabela da CMED). */
    @Modifying(flushAutomatically = true)
    @NativeQuery("""
        INSERT INTO products (name, active_ingredient, concentration, presentation, manufacturer, sku, barcode, category_id,
          sale_price, pmc, minimum_stock, alert_days_before_expiry, anvisa_registration, drug_type, tarja, control_list,
          requires_prescription, retains_prescription, active, created_by, catalog_ggrem, catalog_sale_price)
        SELECT name, active_ingredient, concentration, presentation, manufacturer, sku, barcode, category_id,
          sale_price, pmc, minimum_stock, alert_days_before_expiry, anvisa_registration, drug_type, tarja, control_list,
          requires_prescription, retains_prescription, active, created_by, catalog_ggrem, catalog_sale_price
        FROM json_populate_recordset(NULL::products, CAST(:linhas AS json))""")
    int inserirEmLote(String linhas);

    /** PMC e preço de venda dos produtos vindos da tabela acompanham a lista nova (o preço só se não foi mexido à mão). */
    @Modifying(flushAutomatically = true)
    @NativeQuery("""
        UPDATE products p SET
          pmc = c.pmc,
          sale_price = CASE WHEN p.sale_price = p.catalog_sale_price THEN COALESCE(c.pmc, c.pf, p.sale_price) ELSE p.sale_price END,
          catalog_sale_price = COALESCE(c.pmc, c.pf, p.catalog_sale_price),
          updated_at = NOW()
        FROM medicine_catalog c
        WHERE c.ggrem = p.catalog_ggrem
          AND (p.pmc IS DISTINCT FROM c.pmc OR p.catalog_sale_price IS DISTINCT FROM COALESCE(c.pmc, c.pf, p.catalog_sale_price))""")
    int atualizarPrecosDaTabela();

    @NativeQuery("SELECT barcode, catalog_ggrem FROM products")
    List<Object[]> codigosUsados();

    /** O produto travado até o fim da transação, para alterar sem conflito. */
    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from ProdutoEntity p where p.id = :id")
    Optional<ProdutoEntity> buscarParaAlterar(UUID id);
}
