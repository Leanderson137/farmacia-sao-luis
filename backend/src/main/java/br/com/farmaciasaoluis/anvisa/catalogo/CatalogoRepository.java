package br.com.farmaciasaoluis.anvisa.catalogo;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;

import br.com.farmaciasaoluis.anvisa.catalogo.dto.CatalogoItemResponse;
import br.com.farmaciasaoluis.anvisa.catalogo.dto.SituacaoResponse;

/** Consultas à lista da CMED, com a situação do registro na ANVISA e o produto da farmácia de mesmo código de barras. */
interface CatalogoRepository extends JpaRepository<CatalogoEntity, String> {

    String COLUNAS = """
        SELECT c.ggrem, c.ean1, c.ean2, c.ean3, c.registration, c.product_name AS "productName", c.presentation,
          c.substance, c.laboratory, c.therapeutic_class AS "therapeuticClass", c.product_type AS "productType",
          c.price_regime AS "priceRegime", c.pf::numeric AS pf, c.pmc::numeric AS pmc, c.icms_rate::numeric AS "icmsRate",
          c.icms_exempt AS "icmsExempt", c.hospital_only AS "hospitalOnly", c.tarja, c.marketed_last_year AS "marketedLastYear",
          r.status AS "registrationStatus", r.expires_on AS "registrationExpiresOn", r.control_list AS "controlList"
        """;

    String DE = """
        FROM medicine_catalog c
        LEFT JOIN anvisa_registrations r ON r.registration = c.product_registration
        """;

    /** Com o produto da farmácia que tem o mesmo código de barras (barcode <> '' usa o índice único). */
    String COM_PRODUTO = COLUNAS + """
        , p.id::text AS "productId", p.name AS "productNameInStore"
        """ + DE + """
        LEFT JOIN LATERAL (
          SELECT id, name FROM products WHERE barcode <> '' AND barcode IN (c.ean1, c.ean2, c.ean3) LIMIT 1
        ) p ON TRUE
        """;

    /** Sem diferenciar acentos. */
    String TEXTO = "translate(lower(c.product_name || ' ' || COALESCE(c.substance, '') || ' ' || COALESCE(c.presentation, '') || ' ' "
        + "|| COALESCE(c.laboratory, '')), 'áàâãäéèêëíìîïóòôõöúùûüç', 'aaaaaeeeeiiiiooooouuuuc')";

    @NativeQuery("""
        SELECT kind, file_name AS "fileName", row_count AS "rowCount", published_at AS "publishedAt",
          icms_rate::numeric AS "icmsRate", imported_at AS "importedAt", NULL::int AS "withPmc"
        FROM reference_imports""")
    List<SituacaoResponse.Importacao> importacoes();

    @NativeQuery("SELECT COUNT(*)::int FROM medicine_catalog WHERE pmc IS NOT NULL")
    Integer quantidadeComPmc();

    /** Por código: EAN, registro ou GGREM. */
    @NativeQuery(COM_PRODUTO + """
        WHERE c.ean1 = :codigo OR c.ean2 = :codigo OR c.ean3 = :codigo OR c.registration = :codigo OR c.ggrem = :codigo
        ORDER BY c.product_name, c.ggrem LIMIT :limite""")
    List<CatalogoItemResponse> buscarPorCodigo(String codigo, int limite);

    /** Por palavras (todas precisam aparecer, separadas por espaço em "palavras"). */
    @NativeQuery(COM_PRODUTO + """
        WHERE NOT EXISTS (SELECT 1 FROM unnest(string_to_array(CAST(:palavras AS text), ' ')) palavra
                          WHERE\s""" + TEXTO + """
         NOT LIKE '%' || palavra || '%')
        ORDER BY c.hospital_only, (c.marketed_last_year IS NOT TRUE), c.product_name, c.presentation, c.ggrem LIMIT :limite""")
    List<CatalogoItemResponse> buscarPorPalavras(String palavras, int limite);

    @NativeQuery(COM_PRODUTO + " WHERE c.ean1 = :ean OR c.ean2 = :ean OR c.ean3 = :ean LIMIT 1")
    Optional<CatalogoItemResponse> buscarPorEan(String ean);

    /** A lista inteira, para o "cadastrar todos": comercializados e de balcão primeiro. */
    @NativeQuery(COLUNAS + """
        , NULL::text AS "productId", NULL::text AS "productNameInStore"
        """ + DE + " ORDER BY (c.marketed_last_year IS NOT TRUE), c.hospital_only, c.ggrem")
    List<CatalogoItemResponse> listaCompleta();

    /** Preço Fábrica de cada produto da farmácia, pelo código de barras: id do produto, PF e alíquota de ICMS. */
    @NativeQuery("""
        SELECT p.id::text, c.pf::numeric, c.icms_rate::numeric
        FROM products p
        JOIN LATERAL (
          SELECT pf, icms_rate FROM medicine_catalog
          WHERE (ean1 = p.barcode OR ean2 = p.barcode OR ean3 = p.barcode) AND pf IS NOT NULL LIMIT 1
        ) c ON TRUE
        WHERE p.barcode IS NOT NULL AND p.barcode <> ''""")
    List<Object[]> precosFabrica();
}
