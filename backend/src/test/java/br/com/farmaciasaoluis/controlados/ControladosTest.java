package br.com.farmaciasaoluis.controlados;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import br.com.farmaciasaoluis.TesteDeApi;
import tools.jackson.databind.JsonNode;

/** Controlados e antimicrobianos: receita obrigatória, receitas retidas, saldos e livro. */
class ControladosTest extends TesteDeApi {

    @DynamicPropertySource
    static void banco(DynamicPropertyRegistry registry) {
        bancoVazio(registry);
    }

    private Object receita(String tipo, String emissao) {
        return map("prescriptionType", tipo, "prescriptionNumber", "R" + System.nanoTime() % 1_000_000, "issueDate", emissao,
            "prescriberName", "Dra. Ana", "prescriberCouncil", "CRM", "prescriberCouncilNumber", "12345", "prescriberUf", "CE",
            "patientName", "Paciente", "buyerName", "Comprador", "buyerDocumentType", "RG", "buyerDocument", "2000123");
    }

    @Test
    void antimicrobianoSoSaiComReceitaEElaFicaRegistrada() {
        String produto = produto("Antibióticos", 20, "controlList", "ANTIMICROBIANO");
        entrada(produto, "A1", 10, 8);
        assertThat(post("/sales", map("items", List.of(map("productId", produto, "quantity", 1)), "paymentMethod", "dinheiro",
            "cashReceived", 20)).status()).isEqualTo(400);
        JsonNode venda = ok(post("/sales", map("items", List.of(map("productId", produto, "quantity", 1)), "paymentMethod", "dinheiro",
            "cashReceived", 20, "prescription", receita("antimicrobiano", day(-1)))), 201);
        JsonNode receitas = ok(get("/controlled/prescriptions"));
        assertThat(any(receitas, r -> r.get("saleNumber").asString().equals(venda.get("saleNumber").asString()))).isTrue();
    }

    @Test
    void receitaComDataFuturaERecusada() {
        String produto = produto("Controlados", 30, "controlList", "B1");
        entrada(produto, "C1", 5, 10);
        assertThat(post("/sales", map("items", List.of(map("productId", produto, "quantity", 1)), "paymentMethod", "dinheiro",
            "cashReceived", 30, "prescription", receita("notificacao_b1", day(3)))).status()).isEqualTo(400);
    }

    @Test
    void saldosMostramCadaLoteDoControlado() {
        String produto = produto("Controlados", 30, "controlList", "B1");
        entrada(produto, "S1", 7, 10);
        entrada(produto, "S2", 3, 10);
        JsonNode saldos = ok(get("/controlled/balances"));
        int total = 0;
        for (JsonNode linha : saldos) if (linha.get("productId").asString().equals(produto)) total += linha.get("quantity").asInt();
        assertThat(total).isEqualTo(10);
    }

    @Test
    void livroRegistraAEntradaDoControlado() {
        String produto = produto("Controlados", 30, "controlList", "B1");
        entrada(produto, "LV1", 4, 10);
        JsonNode livro = ok(get("/controlled/ledger?start=" + day(-1) + "&end=" + day(1)));
        assertThat(any(livro.get("movements"), m -> m.get("type").asString().equals("purchase") && m.get("lotNumber").asString().equals("LV1")))
            .isTrue();
    }
}
