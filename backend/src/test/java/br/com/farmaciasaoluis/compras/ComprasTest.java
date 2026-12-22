package br.com.farmaciasaoluis.compras;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import br.com.farmaciasaoluis.TesteDeApi;
import tools.jackson.databind.JsonNode;

/** Compras: fornecedores, pedido de compra recebido por notas de entrada, parcelas e estorno da nota. */
class ComprasTest extends TesteDeApi {

    @DynamicPropertySource
    static void banco(DynamicPropertyRegistry registry) {
        bancoVazio(registry);
    }

    @Test
    void fornecedorPrecisaDeCnpjValidoENaoRepete() {
        assertThat(post("/suppliers", map("cnpj", "11.111.111/1111-11", "legalName", "Inválido")).status()).isEqualTo(400);
        ok(post("/suppliers", map("cnpj", "04.252.011/0001-10", "legalName", "Distribuidora Norte")), 201);
        assertThat(erro(post("/suppliers", map("cnpj", "04252011000110", "legalName", "Repetida")), 409))
            .isEqualTo("Já existe um fornecedor com este CNPJ.");
    }

    @Test
    void pedidoRecebidoEmDuasNotasFicaRecebido() {
        String produto = produto("Analgésicos", 12);
        JsonNode pedido = ok(post("/purchases/orders", map("supplierId", fornecedor(), "expectedDate", day(5),
            "items", List.of(map("productId", produto, "quantity", 10, "unitCost", 3)))), 201);
        String pedidoId = id(pedido);
        assertThat(pedido.get("status").asString()).isEqualTo("draft");
        assertThat(ok(post("/purchases/orders/" + pedidoId + "/send", null)).get("status").asString()).isEqualTo("sent");

        ok(post("/purchases/receipts", nota(pedidoId, produto, "P1", 4)), 201);
        assertThat(ok(get("/purchases/orders/" + pedidoId)).get("status").asString()).isEqualTo("partial");
        ok(post("/purchases/receipts", nota(pedidoId, produto, "P2", 6)), 201);
        assertThat(ok(get("/purchases/orders/" + pedidoId)).get("status").asString()).isEqualTo("received");
    }

    @Test
    void notaParceladaGeraUmaContaAPagarPorParcela() {
        String produto = produto("Analgésicos", 12);
        JsonNode nota = ok(post("/purchases/receipts", map("supplierId", fornecedor(), "invoiceNumber", "5001", "issueDate", day(0),
            "items", List.of(map("productId", produto, "lotNumber", "N1", "expirationDate", day(300), "quantity", 10, "unitCost", 10)),
            "installments", List.of(map("dueDate", day(30), "amount", 40), map("dueDate", day(60), "amount", 60)))), 201);
        assertThat(nota.get("payables").size()).isEqualTo(2);
        assertThat(nota.get("payables").get(1).get("amount").asDouble()).isEqualTo(60);
    }

    @Test
    void parcelasQueNaoFechamOTotalSaoRecusadas() {
        String produto = produto("Analgésicos", 12);
        assertThat(post("/purchases/receipts", map("supplierId", fornecedor(), "invoiceNumber", "5002", "issueDate", day(0),
            "items", List.of(map("productId", produto, "lotNumber", "N2", "expirationDate", day(300), "quantity", 10, "unitCost", 10)),
            "installments", List.of(map("dueDate", day(30), "amount", 40)))).status()).isEqualTo(400);
    }

    @Test
    void estornarANotaTiraOEstoqueECancelaAsContas() {
        String produto = produto("Analgésicos", 12);
        JsonNode nota = ok(post("/purchases/receipts", map("supplierId", fornecedor(), "invoiceNumber", "5003", "issueDate", day(0),
            "items", List.of(map("productId", produto, "lotNumber", "E1", "expirationDate", day(300), "quantity", 8, "unitCost", 5)))), 201);
        String contaId = nota.get("payables").get(0).get("id").asString();
        ok(post("/purchases/receipts/" + id(nota) + "/cancel", map("reason", "Nota lançada em duplicidade")));
        JsonNode lote = ok(get("/products/" + produto)).get("lots").get(0);
        assertThat(lote.get("quantity").asInt()).isZero();
        assertThat(any(ok(get("/finance/payables?status=cancelled")), c -> id(c).equals(contaId))).isTrue();
    }

    @Test
    void estornarUmaNotaNaoReabreOPedidoCancelado() {
        String produto = produto("Analgésicos", 12);
        String pedidoId = id(ok(post("/purchases/orders", map("supplierId", fornecedor(), "expectedDate", day(5),
            "items", List.of(map("productId", produto, "quantity", 10, "unitCost", 3)))), 201));
        String notaId = id(ok(post("/purchases/receipts", nota(pedidoId, produto, "C1", 4)), 201));
        ok(post("/purchases/orders/" + pedidoId + "/cancel", null));
        ok(post("/purchases/receipts/" + notaId + "/cancel", map("reason", "Mercadoria devolvida")));
        assertThat(ok(get("/purchases/orders/" + pedidoId)).get("status").asString()).isEqualTo("cancelled");
    }

    private Map<String, Object> nota(String pedido, String produto, String lote, int quantidade) {
        return map("supplierId", fornecedor(), "purchaseOrderId", pedido, "invoiceNumber", String.valueOf(System.nanoTime() % 100_000_000),
            "issueDate", day(0), "items", List.of(map("productId", produto, "lotNumber", lote, "expirationDate", day(300),
                "quantity", quantidade, "unitCost", 3)));
    }
}
