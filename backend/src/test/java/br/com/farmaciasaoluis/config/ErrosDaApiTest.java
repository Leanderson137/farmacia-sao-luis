package br.com.farmaciasaoluis.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import br.com.farmaciasaoluis.TesteDeApi;

/** Pedidos errados respondem sempre {"message": "..."} em português, com o código HTTP certo. */
class ErrosDaApiTest extends TesteDeApi {

    private static final String NINGUEM = "00000000-0000-0000-0000-000000000000";

    @Autowired
    private JdbcClient jdbc;

    @DynamicPropertySource
    static void banco(DynamicPropertyRegistry registry) {
        bancoVazio(registry);
    }

    @Test
    void enderecoOuMetodoErrado() {
        assertThat(erro(get("/nao-existe"), 404)).isEqualTo("Rota não encontrada.");
        assertThat(erro(delete("/sales"), 404)).isEqualTo("Rota não encontrada.");
    }

    @Test
    void corpoQueNaoEJson() {
        assertThat(erro(send("POST", "/customers", "{quebrado".getBytes(StandardCharsets.UTF_8), "application/json"), 400)).isNotBlank();
        assertThat(erro(send("POST", "/customers", "a=1".getBytes(StandardCharsets.UTF_8), "text/plain"), 415)).isNotBlank();
    }

    @Test
    void registroQueNaoExisteOuIdentificadorInvalido() {
        assertThat(erro(get("/products/" + NINGUEM), 404)).isEqualTo("Produto não encontrado.");
        assertThat(erro(get("/products/abc"), 400)).isEqualTo("O produto é inválido.");
        assertThat(erro(delete("/campaigns/" + NINGUEM), 404)).isEqualTo("Campanha não encontrada.");
        assertThat(erro(delete("/campaigns/abc"), 400)).isEqualTo("A campanha é inválida.");
    }

    @Test
    void cadastroRepetidoDizOQueSeRepetiu() {
        produto("Analgésicos", 10, "barcode", "7891000000017");
        assertThat(erro(post("/products", map("name", "Outro", "categoryId", categoria("Analgésicos"), "salePrice", 5,
            "barcode", "7891000000017")), 409)).isEqualTo("Já existe um produto com este código de barras.");
        assertThat(erro(post("/finance/accounts", map("name", "Caixa da loja", "kind", "cash", "openingBalance", 0)), 409))
            .isEqualTo("Já existe uma conta com este nome.");
    }

    @Test
    void oHojeDoBancoEODaFarmacia() {
        assertThat(jdbc.sql("SHOW TIME ZONE").query(String.class).single()).isEqualTo("America/Fortaleza");
    }
}
