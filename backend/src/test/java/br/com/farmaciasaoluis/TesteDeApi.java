package br.com.farmaciasaoluis;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.StreamSupport;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;

import br.com.farmaciasaoluis.comum.util.Datas;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Base dos testes que usam o sistema de verdade pela API (servidor numa porta livre + banco TEST_DATABASE_URL).
 *
 * Cada classe de teste declara um @DynamicPropertySource que chama {@link #bancoVazio}: assim cada classe
 * sobe o seu próprio sistema, com o banco de teste apagado e recriado pelas migrações, e não depende das outras.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class TesteDeApi {

    protected static final JsonMapper json = JsonMapper.builder().build();
    private static final HttpClient http = HttpClient.newHttpClient();

    @Value("${local.server.port}")
    protected int port;

    /** Banco de teste vazio e rotinas automáticas (backup, alertas, gastos fixos) desligadas. */
    protected static void bancoVazio(DynamicPropertyRegistry registry) {
        BancoDeTeste.apagar();
        registry.add("DATABASE_URL", BancoDeTeste::url);
        registry.add("HOST", () -> "127.0.0.1");
        registry.add("ROTINAS", () -> "desligadas");
    }

    // ------------------------------------------------------------------ chamadas à API

    protected record Resp(int status, JsonNode body, byte[] raw) {
    }

    protected Resp send(String method, String url, Object body, String contentType) {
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

    protected Resp get(String url) {
        return send("GET", url, null, "application/json");
    }

    protected Resp post(String url, Object body) {
        return send("POST", url, body == null ? Map.of() : body, "application/json");
    }

    protected Resp put(String url, Object body) {
        return send("PUT", url, body, "application/json");
    }

    protected Resp patch(String url, Object body) {
        return send("PATCH", url, body, "application/json");
    }

    protected Resp delete(String url) {
        return send("DELETE", url, null, "application/json");
    }

    protected Resp upload(String url, byte[] file) {
        return send("POST", url, file, "application/octet-stream");
    }

    // ------------------------------------------------------------------ conferências

    /** O corpo da resposta, exigindo 200. */
    protected static JsonNode ok(Resp response) {
        return ok(response, 200);
    }

    /** O corpo da resposta, exigindo o código informado (ex.: 201). */
    protected static JsonNode ok(Resp response, int status) {
        if (response.status() != status) {
            throw new AssertionError("Esperava " + status + ", recebeu " + response.status() + ": " + response.body());
        }
        return response.body();
    }

    /** A mensagem de erro, exigindo o código informado (ex.: 400). */
    protected static String erro(Resp response, int status) {
        JsonNode body = ok(response, status);
        return body == null || body.get("message") == null ? null : body.get("message").asString();
    }

    // ------------------------------------------------------------------ dados

    protected static String day(int offset) {
        return LocalDate.now(Datas.FUSO).plusDays(offset).toString();
    }

    protected static JsonNode find(JsonNode array, Predicate<JsonNode> test) {
        return StreamSupport.stream(array.spliterator(), false).filter(test).findFirst().orElse(null);
    }

    protected static boolean any(JsonNode array, Predicate<JsonNode> test) {
        return find(array, test) != null;
    }

    protected static Map<String, Object> map(Object... pairs) {
        Map<String, Object> out = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) out.put((String) pairs[i], pairs[i + 1]);
        return out;
    }

    protected static String id(JsonNode node) {
        return node.get("id").asString();
    }

    /** O id da categoria pelo começo do nome (as categorias vêm das migrações). */
    protected String categoria(String comecoDoNome) {
        return id(find(ok(get("/categories")), c -> c.get("name").asString().startsWith(comecoDoNome)));
    }

    // ------------------------------------------------------------------ cadastros usados por vários testes

    /** O fornecedor de teste (criado na primeira vez). */
    protected String fornecedor() {
        JsonNode fornecedores = ok(get("/suppliers"));
        if (!fornecedores.isEmpty()) return id(fornecedores.get(0));
        return id(ok(post("/suppliers", map("cnpj", "11.222.333/0001-81", "legalName", "Distribuidora Teste LTDA")), 201));
    }

    /** Um produto novo, com nome único. Pares extras vão no cadastro (ex.: "controlList", "B1"). */
    protected String produto(String categoria, double preco, Object... extras) {
        Map<String, Object> dados = map("name", "Produto " + System.nanoTime(), "categoryId", categoria(categoria), "salePrice", preco);
        dados.putAll(map(extras));
        return id(ok(post("/products", dados), 201));
    }

    /** Lança uma nota de entrada com um lote do produto e devolve o id do lote. */
    protected String entrada(String produto, String numeroDoLote, int quantidade, double custo) {
        JsonNode nota = ok(post("/purchases/receipts", map("supplierId", fornecedor(), "invoiceNumber", String.valueOf(System.nanoTime() % 100_000_000),
            "issueDate", day(0), "items", List.of(map("productId", produto, "lotNumber", numeroDoLote, "expirationDate", day(300),
                "quantity", quantidade, "unitCost", custo)))), 201);
        return nota.get("items").get(0).get("lotId").asString();
    }
}
