package br.com.farmaciasaoluis;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.StreamSupport;

import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import br.com.farmaciasaoluis.estoque.validade.AlertaService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * O caminho completo da farmácia pela API, do cadastro à DRE: os mesmos cenários dos testes do sistema anterior.
 * Usa o banco TEST_DATABASE_URL, que é apagado a cada execução.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class FluxoCompletoTest {

    private static final Map<String, String> ids = new HashMap<>();
    private static final JsonMapper json = JsonMapper.builder().build();
    private static final HttpClient http = HttpClient.newHttpClient();

    @DynamicPropertySource
    static void banco(DynamicPropertyRegistry registry) {
        BancoDeTeste.apagar();
        registry.add("DATABASE_URL", BancoDeTeste::url);
        registry.add("HOST", () -> "127.0.0.1");
    }

    @Value("${local.server.port}")
    int port;

    @Autowired
    JdbcTemplate jdbc;

    @Autowired
    AlertaService alertas;

    // ------------------------------------------------------------------ ajudantes

    record Resp(int status, JsonNode body, byte[] raw) {
    }

    private Resp send(String method, String url, Object body, String contentType) {
        try {
            HttpRequest.BodyPublisher publisher = body == null ? HttpRequest.BodyPublishers.noBody()
                : body instanceof byte[] bytes ? HttpRequest.BodyPublishers.ofByteArray(bytes)
                : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body));
            HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api" + url))
                .header("Content-Type", contentType).method(method, publisher).build();
            HttpResponse<byte[]> response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
            JsonNode node = null;
            String type = response.headers().firstValue("Content-Type").orElse("");
            if (type.contains("json") && response.body().length > 0) node = json.readTree(response.body());
            return new Resp(response.statusCode(), node, response.body());
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private Resp get(String url) {
        return send("GET", url, null, "application/json");
    }

    private Resp post(String url, Object body) {
        return send("POST", url, body == null ? Map.of() : body, "application/json");
    }

    private Resp put(String url, Object body) {
        return send("PUT", url, body, "application/json");
    }

    private Resp patch(String url, Object body) {
        return send("PATCH", url, body, "application/json");
    }

    private Resp delete(String url) {
        return send("DELETE", url, null, "application/json");
    }

    private Resp upload(String url, byte[] file) {
        return send("POST", url, file, "application/octet-stream");
    }

    private static JsonNode ok(Resp response) {
        return ok(response, 200);
    }

    private static JsonNode ok(Resp response, int status) {
        if (response.status() != status) {
            throw new AssertionError("Esperava " + status + ", recebeu " + response.status() + ": " + response.body());
        }
        return response.body();
    }

    private static String day(int offset) {
        return LocalDate.now(ZoneOffset.UTC).plusDays(offset).toString();
    }

    private static JsonNode find(JsonNode array, Predicate<JsonNode> test) {
        return StreamSupport.stream(array.spliterator(), false).filter(test).findFirst().orElse(null);
    }

    private static boolean any(JsonNode array, Predicate<JsonNode> test) {
        return find(array, test) != null;
    }

    private static Map<String, Object> map(Object... pairs) {
        Map<String, Object> out = new java.util.LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) out.put((String) pairs[i], pairs[i + 1]);
        return out;
    }

    // ------------------------------------------------------------------ configuração e cadastros

    @Test
    @Order(1)
    void funcionaSemLoginESemRotasDeAutenticacao() {
        ok(get("/products"));
        assertThat(post("/auth/login", map("email", "a@b.c", "password", "x")).status()).isEqualTo(404);
        assertThat(get("/cash/sessions/current").status()).isEqualTo(404);
    }

    @Test
    @Order(2)
    void cadastraFornecedorComCnpjValidoERecusaInvalido() {
        assertThat(post("/suppliers", map("cnpj", "11111111111111", "legalName", "X")).status()).isEqualTo(400);
        JsonNode supplier = ok(post("/suppliers", map("cnpj", "11.222.333/0001-81", "legalName", "Distribuidora Teste LTDA",
            "tradeName", "DistTeste", "paymentTermsDays", 28)), 201);
        ids.put("supplier", supplier.get("id").asString());
    }

    @Test
    @Order(3)
    void cadastraProdutosComumEControlado() {
        JsonNode categories = ok(get("/categories"));
        String analgesic = find(categories, c -> c.get("name").asString().startsWith("Analgésicos")).get("id").asString();
        String controlled = find(categories, c -> c.get("name").asString().equals("Controlados")).get("id").asString();
        JsonNode dipirona = ok(post("/products", map("name", "Dipirona 500mg 10 comp", "categoryId", analgesic, "salePrice", "8,90",
            "barcode", "7891234567895", "minimumStock", 5, "alertDaysBeforeExpiry", 30, "ncm", "30049099")), 201);
        ids.put("dipirona", dipirona.get("id").asString());
        JsonNode clonazepam = ok(post("/products", map("name", "Clonazepam 2mg 30 comp", "categoryId", controlled, "salePrice", 25,
            "controlList", "B1")), 201);
        ids.put("clonazepam", clonazepam.get("id").asString());
        assertThat(clonazepam.get("retainsPrescription").asBoolean()).isTrue();
    }

    // ------------------------------------------------------------------ compras e estoque

    @Test
    @Order(4)
    void lancaANotaDeEntradaComRateioDeFreteEGeraContasAPagar() {
        JsonNode receipt = ok(post("/purchases/receipts", map("supplierId", ids.get("supplier"), "invoiceNumber", "1001", "issueDate", day(0),
            "freight", 10, "items", List.of(
                map("productId", ids.get("dipirona"), "lotNumber", "a100", "expirationDate", day(20), "quantity", 10, "unitCost", 2),
                map("productId", ids.get("dipirona"), "lotNumber", "B200", "expirationDate", day(300), "quantity", 40, "unitCost", 2.5),
                map("productId", ids.get("clonazepam"), "lotNumber", "C1", "expirationDate", day(400), "quantity", 20, "unitCost", 5)))), 201);
        // produtos = 20 + 100 + 100 = 220; frete 10 => fator 230/220
        assertThat(receipt.get("total").asDouble()).isEqualTo(230);
        JsonNode lotA = find(receipt.get("items"), i -> i.get("lotNumber").asString().equals("A100"));
        assertThat(lotA.get("landedUnitCost").asDouble()).isCloseTo(2 * 230 / 220.0, within(0.0001));
        assertThat(receipt.get("payables").size()).isEqualTo(1);
        assertThat(receipt.get("payables").get(0).get("amount").asDouble()).isEqualTo(230);
        ids.put("lotA", lotA.get("lotId").asString());
        ids.put("lotB", find(receipt.get("items"), i -> i.get("lotNumber").asString().equals("B200")).get("lotId").asString());
    }

    @Test
    @Order(5)
    void recusaOMesmoLoteComValidadeDiferente() {
        assertThat(post("/purchases/receipts", map("supplierId", ids.get("supplier"), "invoiceNumber", "1002", "issueDate", day(0),
            "items", List.of(map("productId", ids.get("dipirona"), "lotNumber", "A100", "expirationDate", day(25), "quantity", 1, "unitCost", 2))))
            .status()).isEqualTo(409);
    }

    @Test
    @Order(6)
    void ajusteGravaADiferencaEPermiteZerar() {
        JsonNode entry = ok(post("/purchases/receipts", map("supplierId", ids.get("supplier"), "invoiceNumber", "1003", "issueDate", day(0),
            "items", List.of(map("productId", ids.get("dipirona"), "lotNumber", "Z9", "expirationDate", day(200), "quantity", 3, "unitCost", 1)))), 201);
        JsonNode adjust = ok(post("/movements", map("lotId", entry.get("items").get(0).get("lotId").asString(), "type", "adjustment", "newQuantity", 0, "reason", "Avaria na caixa")), 201);
        assertThat(adjust.get("quantityDelta").asInt()).isEqualTo(-3);
        assertThat(adjust.get("balanceAfter").asInt()).isEqualTo(0);
    }

    @Test
    @Order(7)
    void naoDeixaOSaldoFicarNegativo() {
        assertThat(post("/movements", map("lotId", ids.get("lotA"), "type", "loss", "quantity", 999, "lossReason", "avaria")).status()).isEqualTo(400);
    }

    // ------------------------------------------------------------------ vendas

    @Test
    @Order(8)
    void vendeEmDinheiroBaixandoPorFefoComCustoDoLote() {
        JsonNode sale = ok(post("/sales", map("items", List.of(map("productId", ids.get("dipirona"), "quantity", 12)),
            "paymentMethod", "dinheiro", "cashReceived", 110)), 201);
        assertThat(sale.get("total").asDouble()).isCloseTo(106.8, within(0.01));
        assertThat(sale.get("changeGiven").asDouble()).isCloseTo(3.2, within(0.01));
        ids.put("cashSale", sale.get("id").asString());
        JsonNode receipt = ok(get("/sales/" + sale.get("saleNumber").asString() + "/receipt"));
        // 10 do lote A100 (vence antes) + 2 do B200
        assertThat(find(receipt.get("items"), i -> i.get("lotNumber").asString().equals("A100")).get("quantity").asInt()).isEqualTo(10);
        double expectedCost = 10 * (2 * 230 / 220.0) + 2 * (2.5 * 230 / 220.0);
        assertThat(receipt.get("costTotal").asDouble()).isCloseTo(expectedCost, within(0.001));
        assertThat(receipt.get("fiscalStatus").asString()).isEqualTo("pending");
    }

    @Test
    @Order(9)
    void recusaDescontoAcimaDe100() {
        assertThat(post("/sales", map("items", List.of(map("productId", ids.get("dipirona"), "quantity", 1, "discountPercent", 150)),
            "paymentMethod", "dinheiro", "cashReceived", 10)).status()).isEqualTo(400);
    }

    @Test
    @Order(10)
    void vendaEmPixViraContaAReceberComTaxaConfigurada() {
        ok(put("/finance/payment-settings", map("settings", List.of(map("method", "pix", "feePercent", 1, "settlementDays", 0)))));
        JsonNode sale = ok(post("/sales", map("items", List.of(map("productId", ids.get("dipirona"), "quantity", 10)),
            "paymentMethod", "pix", "authorizationCode", "E2E123")), 201);
        ids.put("pixSale", sale.get("id").asString());
        JsonNode mine = find(ok(get("/finance/receivables?status=pending")), r -> sale.get("id").asString().equals(r.get("saleId").asString()));
        assertThat(mine.get("grossAmount").asDouble()).isCloseTo(89, within(0.01));
        assertThat(mine.get("feeAmount").asDouble()).isCloseTo(0.89, within(0.01));
        assertThat(mine.get("amount").asDouble()).isCloseTo(88.11, within(0.01));
    }

    @Test
    @Order(11)
    void controladoExigeReceitaEEntraNoLivroDeControlados() {
        assertThat(post("/sales", map("items", List.of(map("productId", ids.get("clonazepam"), "quantity", 1)),
            "paymentMethod", "dinheiro", "cashReceived", 25)).status()).isEqualTo(400);
        JsonNode sale = ok(post("/sales", map("items", List.of(map("productId", ids.get("clonazepam"), "quantity", 2)),
            "paymentMethod", "dinheiro", "cashReceived", 50, "prescription", map(
                "prescriptionType", "notificacao_b1", "prescriptionNumber", "CE123456", "issueDate", day(-1),
                "prescriberName", "Dra. Ana", "prescriberCouncil", "CRM", "prescriberCouncilNumber", "12345", "prescriberUf", "ce",
                "patientName", "Paciente Teste", "buyerName", "Comprador Teste", "buyerDocumentType", "RG", "buyerDocument", "2000123"))), 201);
        assertThat(sale.get("total").asDouble()).isEqualTo(50);
        JsonNode ledger = ok(get("/controlled/ledger?start=" + day(-1) + "&end=" + day(1)));
        JsonNode saleRow = find(ledger.get("movements"), m -> m.get("type").asString().equals("sale"));
        assertThat(saleRow.get("prescriberName").asString()).isEqualTo("Dra. Ana");
        assertThat(saleRow.get("productBalanceAfter").asInt()).isEqualTo(18);
    }

    @Test
    @Order(12)
    void devolveParcialmenteEmDinheiroComRetornoAoEstoque() {
        JsonNode receipt = find(ok(get("/sales?status=completed")), s -> s.get("id").asString().equals(ids.get("cashSale")));
        JsonNode detail = ok(get("/sales/" + receipt.get("saleNumber").asString() + "/receipt"));
        JsonNode itemB = find(detail.get("items"), i -> i.get("lotNumber").asString().equals("B200"));
        JsonNode result = ok(post("/sales/" + ids.get("cashSale") + "/returns", map("kind", "return", "reason", "Cliente desistiu",
            "refundMethod", "dinheiro", "items", List.of(map("saleItemId", itemB.get("id").asString(), "quantity", 1, "restock", true)))), 201);
        assertThat(result.get("saleStatus").asString()).isEqualTo("partially_returned");
        assertThat(result.get("refundAmount").asDouble()).isCloseTo(8.9, within(0.01));
    }

    @Test
    @Order(13)
    void cancelaAVendaEmPixComEstornoECancelaAContaAReceber() {
        JsonNode result = ok(post("/sales/" + ids.get("pixSale") + "/returns", map("kind", "cancellation", "reason", "Erro de digitação",
            "refundMethod", "estorno_cartao")), 201);
        assertThat(result.get("saleStatus").asString()).isEqualTo("cancelled");
        assertThat(any(ok(get("/finance/receivables?status=cancelled")), r -> ids.get("pixSale").equals(r.get("saleId").asString()))).isTrue();
    }

    @Test
    @Order(14)
    void dinheiroDasVendasEntraDiretoNaContaCaixaDaLoja() {
        JsonNode accounts = ok(get("/finance/accounts"));
        JsonNode cash = find(accounts, a -> "store_cash".equals(a.get("systemKey").asString()));
        JsonNode bank = find(accounts, a -> "main_bank".equals(a.get("systemKey").asString()));
        // 106,80 + 50 (controlado) - 8,90 reembolso
        assertThat(cash.get("balance").asDouble()).isCloseTo(147.9, within(0.01));
        // Depósito do dinheiro no banco é uma transferência entre contas
        ok(post("/finance/transactions", map("kind", "transfer", "accountId", cash.get("id").asString(), "targetAccountId", bank.get("id").asString(),
            "amount", 100, "description", "Depósito")), 201);
        JsonNode after = find(ok(get("/finance/accounts")), a -> a.get("id").asString().equals(cash.get("id").asString()));
        assertThat(after.get("balance").asDouble()).isCloseTo(47.9, within(0.01));
    }

    // ------------------------------------------------------------------ inventário, alertas e financeiro

    @Test
    @Order(15)
    void inventarioAplicaADiferencaContada() {
        JsonNode count = ok(post("/inventory", map("description", "Contagem geral")), 201);
        JsonNode itemB = find(count.get("items"), i -> i.get("lotNumber").asString().equals("B200"));
        int system = itemB.get("systemQuantity").asInt();
        ok(put("/inventory/" + count.get("id").asString() + "/counts", map("items", List.of(map("itemId", itemB.get("id").asString(), "countedQuantity", system - 2)))));
        ok(post("/inventory/" + count.get("id").asString() + "/close", null));
        JsonNode lots = ok(get("/products/" + ids.get("dipirona"))).get("lots");
        assertThat(find(lots, l -> l.get("lotNumber").asString().equals("B200")).get("quantity").asInt()).isEqualTo(system - 2);
    }

    @Test
    @Order(16)
    void aRotinaDeValidadeNaoDuplicaAlertas() {
        jdbc.update("UPDATE lots SET quantity = 5, expiration_date = CURRENT_DATE + 3 WHERE id = ?::uuid", ids.get("lotA"));
        AlertaService.Verificacao first = alertas.checkExpirations();
        AlertaService.Verificacao second = alertas.checkExpirations();
        assertThat(first.alerts()).isGreaterThan(0);
        assertThat(second.alerts()).isZero();
    }

    @Test
    @Order(17)
    void pagaANotaERefleteNoExtrato() {
        JsonNode bank = find(ok(get("/finance/accounts")), a -> "main_bank".equals(a.get("systemKey").asString()));
        JsonNode payable = ok(get("/finance/payables?status=pending")).get(0);
        ok(post("/finance/payables/" + payable.get("id").asString() + "/pay", map("accountId", bank.get("id").asString())));
        JsonNode after = find(ok(get("/finance/accounts")), a -> a.get("id").asString().equals(bank.get("id").asString()));
        assertThat(after.get("balance").asDouble()).isCloseTo(bank.get("balance").asDouble() - 230, within(0.01));
    }

    @Test
    @Order(18)
    void dreFechaComVendasDevolucoesECmv() {
        JsonNode dre = ok(get("/finance/dre?start=" + day(-1) + "&end=" + day(1)));
        java.util.function.ToDoubleFunction<String> line = key -> find(dre.get("lines"), l -> l.get("key").asString().equals(key)).get("value").asDouble();
        // Vendas não canceladas: dinheiro 106,80 + controlado 50 = 156,80 (sem descontos)
        assertThat(line.applyAsDouble("receita_bruta")).isCloseTo(156.8, within(0.01));
        assertThat(line.applyAsDouble("devolucoes")).isCloseTo(-8.9, within(0.01));
        assertThat(line.applyAsDouble("receita_liquida")).isCloseTo(147.9, within(0.01));
        assertThat(line.applyAsDouble("cmv")).isNegative();
        assertThat(line.applyAsDouble("lucro_bruto")).isCloseTo(line.applyAsDouble("receita_liquida") + line.applyAsDouble("cmv"), within(0.01));
    }

    @Test
    @Order(19)
    void vendeComDescontoERegistraNaAuditoria() {
        JsonNode sale = ok(post("/sales", map("items", List.of(map("productId", ids.get("dipirona"), "quantity", 1, "discountPercent", 10)),
            "paymentMethod", "dinheiro", "cashReceived", 10)), 201);
        assertThat(sale.get("total").asDouble()).isCloseTo(8.01, within(0.01));
        assertThat(any(ok(get("/audit?entity=sale")), a -> a.get("action").asString().equals("sale_discount"))).isTrue();
    }

    @Test
    @Order(20)
    void registraAuditoriaDasOperacoesSensiveis() {
        JsonNode audit = ok(get("/audit?entity=sale"));
        assertThat(any(audit, a -> a.get("action").asString().equals("sale_cancel"))).isTrue();
        assertThat(any(audit, a -> a.get("action").asString().equals("sale_return"))).isTrue();
    }

    @Test
    @Order(21)
    void relatoriosRespondem() {
        for (String url : List.of("/reports/abc", "/reports/turnover", "/reports/stock-valuation", "/reports/losses",
            "/finance/cash-flow", "/settings/fiscal-documents")) {
            ok(get(url));
        }
    }

    // ------------------------------------------------------------------ tabelas da ANVISA e da CMED

    private static byte[] cmedWorkbook() throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet head = workbook.createSheet("Cabeçalho");
            head.createRow(0).createCell(0).setCellValue("Secretaria Executiva - CMED");
            head.createRow(1).createCell(0).setCellValue("Publicada em 09/11/2026 17h30min.");
            Sheet sheet = workbook.createSheet("Lista PMVG");
            String[][] rows = {
                {"SUBSTÂNCIA", "CNPJ", "LABORATÓRIO", "CÓDIGO GGREM", "REGISTRO", "EAN 1", "EAN 2", "EAN 3", "PRODUTO", "APRESENTAÇÃO",
                    "CLASSE TERAPÊUTICA", "TIPO DE PRODUTO (STATUS DO PRODUTO)", "REGIME DE PREÇO", "PF Sem Impostos", "PF 0%", "PF 20 %", "PF 20 %  ALC",
                    "RESTRIÇÃO HOSPITALAR", "ICMS 0%", "COMERCIALIZAÇÃO 2025", "TARJA"},
                {"DIPIRONA MONOIDRATADA", "00.000.000/0001-00", "LAB TESTE LTDA", "500000000000001", "1000000010017", "7891234567895", "    -     ", "    -     ",
                    "DIPIRONA", "500 MG COM CT BL AL X 10", "N2B - ANALGÉSICOS", "Genérico", "Regulado", "2,10", "2,40", "3,00", "2,90", "Não", "Não", "Sim", "Tarja Sem Tarja"},
                {"CLONAZEPAM", "00.000.000/0001-00", "LAB TESTE LTDA", "500000000000002", "1000000020011", "7890000000017", "    -     ", "    -     ",
                    "CLONAZEPAM", "2 MG COM CT BL AL X 30", "N3A - ANTIEPILÉPTICOS", "Similar", "Regulado", "9,00", "9,50", "1.234,56*", "11,00", "Não", "Sim", "Sim", "Tarja Preta"}
            };
            for (int r = 0; r < rows.length; r++) {
                Row row = sheet.createRow(r);
                for (int c = 0; c < rows[r].length; c++) row.createCell(c).setCellValue(rows[r][c]);
            }
            workbook.write(out);
            return out.toByteArray();
        }
    }

    private static byte[] registrationsCsv() {
        return String.join("\r\n",
            "TIPO_PRODUTO;NOME_PRODUTO;DATA_FINALIZACAO_PROCESSO;CATEGORIA_REGULATORIA;NUMERO_REGISTRO_PRODUTO;DATA_VENCIMENTO_REGISTRO;NUMERO_PROCESSO;CLASSE_TERAPEUTICA;EMPRESA_DETENTORA_REGISTRO;SITUACAO_REGISTRO;PRINCIPIO_ATIVO",
            "\"MEDICAMENTO\";\"DIPIRONA\";\"01/01/2010\";\"Genérico\";100000001;\"012030\";\"1\";\"ANALGESICOS\";\"00000000000100 - LAB TESTE LTDA\";\"Inativo\";\"dipirona\"",
            "\"MEDICAMENTO\";\"DIPIRONA\";\"01/01/2020\";\"Genérico\";100000001;\"012030\";\"2\";\"ANALGESICOS\";\"00000000000100 - LAB TESTE LTDA\";\"Ativo\";\"dipirona\"",
            "\"MEDICAMENTO\";\"CLONAZEPAM\";\"01/01/2020\";\"Similar\";100000002;\"012031\";\"3\";\"ANSIOLITICOS\";\"00000000000100 - LAB TESTE LTDA\";\"Ativo\";\"clonazepam (port. 344/98 lista b 1)\"")
            .getBytes(StandardCharsets.ISO_8859_1);
    }

    private Resp uploadCatalog(byte[] body, String fileName) {
        return upload("/catalog/import?fileName=" + URLEncoder.encode(fileName, StandardCharsets.UTF_8) + "&icmsRate=20", body);
    }

    @Test
    @Order(22)
    void importaAListaDaCmedEOsRegistrosDaAnvisa() throws Exception {
        JsonNode prices = ok(uploadCatalog(cmedWorkbook(), "Lista_PMVG.xlsx"), 201);
        assertThat(prices.get("kind").asString()).isEqualTo("cmed_prices");
        assertThat(prices.get("rows").asInt()).isEqualTo(2);
        assertThat(prices.get("publishedAt").asString()).isEqualTo("09/11/2026");
        assertThat(prices.get("icmsRate").asDouble()).isEqualTo(20);
        assertThat(prices.get("hasPmc").asBoolean()).isFalse();
        JsonNode registrations = ok(uploadCatalog(registrationsCsv(), "DADOS_ABERTOS_MEDICAMENTOS.csv"), 201);
        assertThat(registrations.get("kind").asString()).isEqualTo("anvisa_registrations");
        assertThat(registrations.get("rows").asInt()).isEqualTo(2);
        assertThat(registrations.get("active").asInt()).isEqualTo(2);
        assertThat(ok(get("/catalog/status")).get("cmedPrices").get("rowCount").asInt()).isEqualTo(2);
        assertThat(uploadCatalog("qualquer coisa".getBytes(StandardCharsets.UTF_8), "x.txt").status()).isEqualTo(400);
    }

    @Test
    @Order(23)
    void encontraPeloCodigoDeBarrasEMontaORascunhoDoProduto() {
        JsonNode item = ok(get("/catalog/ean/7891234567895"));
        assertThat(item.get("pf").asDouble()).isEqualTo(3);
        assertThat(item.get("registrationStatus").asString()).isEqualTo("Ativo");
        assertThat(item.get("productId").asString()).isEqualTo(ids.get("dipirona"));
        JsonNode draft = item.get("draft");
        assertThat(draft.get("barcode").asString()).isEqualTo("7891234567895");
        assertThat(draft.get("drugType").asString()).isEqualTo("generico");
        assertThat(draft.get("tarja").asString()).isEqualTo("sem_tarja");
        assertThat(draft.get("concentration").asString()).isEqualTo("500 MG");
        assertThat(draft.get("requiresPrescription").asBoolean()).isFalse();
        JsonNode clonazepam = ok(get("/catalog/search?q=" + URLEncoder.encode("clonazepam 2 mg", StandardCharsets.UTF_8))).get(0);
        assertThat(clonazepam.get("pf").asDouble()).isCloseTo(1234.56, within(0.01));
        assertThat(clonazepam.get("draft").get("tarja").asString()).isEqualTo("preta");
        assertThat(clonazepam.get("draft").get("controlList").asString()).isEqualTo("B1");
        assertThat(clonazepam.get("draft").get("retainsPrescription").asBoolean()).isTrue();
    }

    @Test
    @Order(24)
    void informaOPrecoFabricaDosProdutosCadastrados() {
        JsonNode price = ok(get("/catalog/factory-prices")).get(ids.get("dipirona"));
        assertThat(price.get("pf").asDouble()).isEqualTo(3);
        assertThat(price.get("icmsRate").asDouble()).isEqualTo(20);
        assertThat(price.size()).isEqualTo(2);
    }

    @Test
    @Order(25)
    void cadastraTodosOsItensDaListaSemDuplicar() {
        JsonNode summary = ok(post("/catalog/register-all", map("minimumStock", 20, "alertDaysBeforeExpiry", 15)), 201);
        // A dipirona da lista já existe (mesmo código de barras): só o clonazepam é cadastrado, e inativo.
        assertThat(summary.get("created").asInt()).isEqualTo(1);
        assertThat(summary.get("createdActive").asInt()).isEqualTo(0);
        assertThat(summary.get("skippedDuplicatedBarcode").asInt()).isEqualTo(1);
        assertThat(summary.get("minimumStock").asInt()).isEqualTo(20);
        JsonNode product = ok(get("/products/barcode/7890000000017")).get("product");
        assertThat(product.get("minimumStock").asInt()).isEqualTo(20);
        assertThat(product.get("alertDaysBeforeExpiry").asInt()).isEqualTo(15);
        assertThat(product.get("salePrice").asDouble()).isEqualTo(1234.56);
        assertThat(product.get("availableQuantity").asInt()).isEqualTo(0);
        assertThat(product.get("categoryName").asString()).isEqualTo("Controlados");
        assertThat(product.get("tarja").asString()).isEqualTo("preta");
        assertThat(product.get("controlList").asString()).isEqualTo("B1");
        assertThat(product.get("retainsPrescription").asBoolean()).isTrue();
        assertThat(product.get("active").asBoolean()).isFalse();
        assertThat(ok(post("/catalog/register-all", map()), 201).get("created").asInt()).isEqualTo(0);
    }

    @Test
    @Order(26)
    void paginaEResumeAListaDeProdutos() {
        assertThat(ok(get("/products?limit=1&sort=stock")).size()).isEqualTo(1);
        assertThat(ok(get("/products/summary?active=all")).get("count").asInt()).isGreaterThanOrEqualTo(3);
        assertThat(ok(get("/products/overview")).get("inactive").asInt()).isGreaterThanOrEqualTo(1);
        assertThat(any(ok(get("/products?search=clonazepam%202&active=all")), p -> "7890000000017".equals(p.get("barcode").asString()))).isTrue();
    }

    @Test
    @Order(27)
    void aNotaDeEntradaAtivaOProdutoQueVeioDaTabela() {
        JsonNode product = ok(get("/products/barcode/7890000000017")).get("product");
        String id = product.get("id").asString();
        assertThat(product.get("active").asBoolean()).isFalse();
        ok(post("/purchases/receipts", map("supplierId", ids.get("supplier"), "invoiceNumber", "1004", "issueDate", day(0),
            "items", List.of(map("productId", id, "lotNumber", "CMED1", "expirationDate", "2030-01-31", "quantity", 6, "unitCost", 10)))), 201);
        JsonNode after = ok(get("/products/" + id));
        assertThat(after.get("availableQuantity").asInt()).isEqualTo(6);
        assertThat(after.get("active").asBoolean()).isTrue();
    }

    // ------------------------------------------------------------------ gastos fixos

    @Test
    @Order(28)
    void gastosFixosGeramAContaDeCadaMesUmaVezSoAjustamOValorEPausam() {
        JsonNode rent = find(ok(get("/finance/chart-of-accounts")), c -> c.get("name").asString().equals("Aluguel"));
        String id = ok(post("/finance/recurring", map("description", "Aluguel teste", "chartAccountId", rent.get("id").asString(),
            "amount", 1500, "dueDay", 31, "variableAmount", true)), 201).get("id").asString();
        // Listar de novo não duplica: uma conta para este mês e outra para o próximo.
        ok(get("/finance/recurring"));
        JsonNode item = find(ok(get("/finance/recurring")).get("items"), r -> r.get("id").asString().equals(id));
        assertThat(item.get("amount").asDouble()).isEqualTo(1500);
        assertThat(item.get("dueDay").asInt()).isEqualTo(31);
        assertThat(item.get("currentStatus").asString()).isEqualTo("open");
        assertThat(item.get("currentEstimated").asBoolean()).isTrue();
        Predicate<JsonNode> mine = p -> id.equals(p.get("recurringExpenseId").asString());
        List<JsonNode> bills = StreamSupport.stream(ok(get("/finance/payables?status=pending")).spliterator(), false).filter(mine).toList();
        assertThat(bills).hasSize(2);
        // Dia 31 vira o último dia de meses menores.
        for (JsonNode bill : bills) assertThat(Integer.parseInt(bill.get("dueDate").asString().substring(8, 10))).isGreaterThanOrEqualTo(28);
        // A fatura chegou: confirma o valor real.
        String first = bills.get(0).get("id").asString();
        ok(patch("/finance/payables/" + first, map("amount", "1.480,90")));
        JsonNode adjusted = find(ok(get("/finance/payables?status=pending")), p -> p.get("id").asString().equals(first));
        assertThat(adjusted.get("amount").asDouble()).isEqualTo(1480.9);
        assertThat(adjusted.get("estimated").asBoolean()).isFalse();
        // Pausar cancela as futuras; retomar devolve com o valor que tinham.
        ok(post("/finance/recurring/" + id + "/active", map("active", false)));
        ok(post("/finance/recurring/" + id + "/active", map("active", true)));
        assertThat(StreamSupport.stream(ok(get("/finance/payables?status=pending")).spliterator(), false).filter(mine).count()).isEqualTo(2);
        ok(delete("/finance/recurring/" + id));
    }
}
