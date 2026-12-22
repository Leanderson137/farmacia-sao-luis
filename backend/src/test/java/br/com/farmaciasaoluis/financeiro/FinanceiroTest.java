package br.com.farmaciasaoluis.financeiro;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import br.com.farmaciasaoluis.TesteDeApi;
import tools.jackson.databind.JsonNode;

/** Financeiro: contas a pagar e a receber, saldos das contas, transferências, plano de contas e DRE. */
class FinanceiroTest extends TesteDeApi {

    @DynamicPropertySource
    static void banco(DynamicPropertyRegistry registry) {
        bancoVazio(registry);
    }

    private String planoDeContas(String codigo) {
        return id(find(ok(get("/finance/chart-of-accounts")), c -> c.get("code").asString().equals(codigo)));
    }

    private JsonNode conta(String chaveDoSistema) {
        return find(ok(get("/finance/accounts")), a -> chaveDoSistema.equals(a.get("systemKey").asString()));
    }

    @Test
    void contaParceladaDivideOValorSemPerderCentavos() {
        ok(post("/finance/payables", map("description", "Reforma", "chartAccountId", planoDeContas("3.11"), "amount", 100,
            "dueDate", "2027-01-10", "installments", 3)), 201);
        List<JsonNode> parcelas = new ArrayList<>();
        ok(get("/finance/payables?status=pending")).forEach(c -> { if (c.get("description").asString().startsWith("Reforma")) parcelas.add(c); });
        assertThat(parcelas).hasSize(3);
        assertThat(parcelas.stream().mapToDouble(c -> c.get("amount").asDouble()).sum()).isCloseTo(100, within(0.001));
        assertThat(parcelas.stream().map(c -> c.get("dueDate").asString()).toList()).containsExactly("2027-01-10", "2027-02-10", "2027-03-10");
    }

    @Test
    void pagarTiraDoSaldoDaContaENaoPagaDuasVezes() {
        String contaId = ok(post("/finance/payables", map("description", "Energia", "chartAccountId", planoDeContas("3.04"),
            "amount", 250, "dueDate", day(5))), 201).get("ids").get(0).asString();
        JsonNode banco = conta("main_bank");
        ok(post("/finance/payables/" + contaId + "/pay", map("accountId", id(banco))));
        assertThat(conta("main_bank").get("balance").asDouble()).isCloseTo(banco.get("balance").asDouble() - 250, within(0.001));
        assertThat(post("/finance/payables/" + contaId + "/pay", map("accountId", id(banco))).status()).isIn(400, 409);
    }

    @Test
    void receberEntraNoSaldoDaConta() {
        JsonNode criada = ok(post("/finance/receivables", map("description", "Convênio", "chartAccountId", planoDeContas("1.03"),
            "amount", 80, "dueDate", day(10))), 201);
        String id = criada.has("id") ? id(criada) : criada.get("ids").get(0).asString();
        JsonNode caixa = conta("store_cash");
        ok(post("/finance/receivables/" + id + "/receive", map("accountId", id(caixa))));
        assertThat(conta("store_cash").get("balance").asDouble()).isCloseTo(caixa.get("balance").asDouble() + 80, within(0.001));
    }

    @Test
    void transferenciaPrecisaDeDuasContasDiferentes() {
        String caixa = id(conta("store_cash"));
        assertThat(erro(post("/finance/transactions", map("kind", "transfer", "accountId", caixa, "targetAccountId", caixa,
            "amount", 10, "description", "Depósito")), 400)).isEqualTo("Escolha contas diferentes para a transferência.");
    }

    @Test
    void planoDeContasNaoTemMaisAsCategoriasDoSistemaAntigo() {
        JsonNode plano = ok(get("/finance/chart-of-accounts"));
        assertThat(any(plano, c -> "cash_difference".equals(c.get("systemKey").asString()))).isFalse();
        assertThat(any(plano, c -> "supplier_credit".equals(c.get("systemKey").asString()))).isFalse();
        assertThat(any(plano, c -> "sale_refund".equals(c.get("systemKey").asString()))).isTrue();
    }

    @Test
    void dreRecusaPeriodoInvertido() {
        assertThat(erro(get("/finance/dre?start=" + day(10) + "&end=" + day(0)), 400)).isEqualTo("A data inicial deve ser anterior à final.");
        ok(get("/finance/dre?start=" + day(-30) + "&end=" + day(0)));
    }
}
