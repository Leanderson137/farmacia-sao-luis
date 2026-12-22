package br.com.farmaciasaoluis.estoque;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import br.com.farmaciasaoluis.TesteDeApi;
import tools.jackson.databind.JsonNode;

/** Estoque: perdas, ajustes, correção e descarte de lote, e o histórico de movimentações. */
class EstoqueTest extends TesteDeApi {

    @DynamicPropertySource
    static void banco(DynamicPropertyRegistry registry) {
        bancoVazio(registry);
    }

    private String produto;
    private String lote;

    /** Cada teste recebe um produto novo com um lote de 20 unidades, lançado por nota de entrada. */
    @BeforeEach
    void produtoComEstoque() {
        produto = produto("Analgésicos", 10);
        lote = entrada(produto, "L1", 20, 4);
    }

    private int saldo() {
        return find(ok(get("/products/" + produto)).get("lots"), l -> l.get("id").asString().equals(lote)).get("quantity").asInt();
    }

    @Test
    void perdaBaixaOSaldoEGuardaOMotivo() {
        JsonNode perda = ok(post("/movements", map("lotId", lote, "type", "loss", "quantity", 3, "lossReason", "avaria")), 201);
        assertThat(perda.get("quantityDelta").asInt()).isEqualTo(-3);
        assertThat(perda.get("balanceAfter").asInt()).isEqualTo(17);
        assertThat(saldo()).isEqualTo(17);
        JsonNode historico = ok(get("/movements?lotId=" + lote + "&type=loss"));
        assertThat(historico.get(0).get("lossReason").asString()).isEqualTo("avaria");
    }

    @Test
    void perdaSemMotivoValidoERecusada() {
        assertThat(erro(post("/movements", map("lotId", lote, "type", "loss", "quantity", 1, "lossReason", "sumiu")), 400))
            .isEqualTo("O motivo da perda é inválido.");
        assertThat(saldo()).isEqualTo(20);
    }

    @Test
    void ajusteLevaOSaldoParaAQuantidadeContada() {
        JsonNode ajuste = ok(post("/movements", map("lotId", lote, "type", "adjustment", "newQuantity", 25, "reason", "Contagem")), 201);
        assertThat(ajuste.get("quantityDelta").asInt()).isEqualTo(5);
        assertThat(saldo()).isEqualTo(25);
    }

    @Test
    void naoAceitaTipoDeMovimentacaoQueNaoExisteMais() {
        assertThat(get("/movements?type=supplier_return").status()).isEqualTo(400);
        assertThat(post("/movements", map("lotId", lote, "type", "entry", "quantity", 1)).status()).isEqualTo(400);
    }

    @Test
    void corrigeOsDadosDoLote() {
        ok(put("/lots/" + lote, map("lotNumber", "l1-b", "manufactureDate", day(-30), "expirationDate", day(365), "unitCost", 4.5)));
        JsonNode corrigido = find(ok(get("/products/" + produto)).get("lots"), l -> l.get("id").asString().equals(lote));
        assertThat(corrigido.get("lotNumber").asString()).isEqualTo("L1-B");
        assertThat(corrigido.get("expirationDate").asString()).isEqualTo(day(365));
    }

    @Test
    void descarteZeraOLoteComoPerda() {
        ok(post("/lots/" + lote + "/discard", map("lossReason", "vencimento")));
        assertThat(saldo()).isZero();
        JsonNode perda = ok(get("/movements?lotId=" + lote + "&type=loss")).get(0);
        assertThat(perda.get("quantityDelta").asInt()).isEqualTo(-20);
        assertThat(perda.get("lossReason").asString()).isEqualTo("vencimento");
    }

    @Test
    void valorDoEstoqueAcompanhaOSaldo() {
        double antes = custoDosAnalgesicos();
        ok(post("/movements", map("lotId", lote, "type", "loss", "quantity", 5, "lossReason", "avaria")), 201);
        assertThat(custoDosAnalgesicos()).isCloseTo(antes - 5 * 4, within(0.0001));
    }

    private double custoDosAnalgesicos() {
        return find(ok(get("/reports/stock-valuation")).get("categories"),
            c -> c.get("categoryName").asString().startsWith("Analgésicos")).get("costValue").asDouble();
    }
}
