package br.com.farmaciasaoluis.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import br.com.farmaciasaoluis.TesteDeApi;

/** As telas servidas pelo backend: depois de uma atualização, o navegador não pode ficar com a página antiga guardada. */
class TelasTest extends TesteDeApi {

    @TempDir
    static Path telas;

    @DynamicPropertySource
    static void banco(DynamicPropertyRegistry registry) throws IOException {
        bancoVazio(registry);
        gravar("index.html", "inicio");
        gravar("vendas/index.html", "vendas");
        gravar("favicon.png", "icone");
        gravar("_next/static/chunks/a1b2.js", "codigo");
        registry.add("FRONTEND_DIR", telas::toString);
    }

    private static void gravar(String nome, String conteudo) throws IOException {
        Files.createDirectories(telas.resolve(nome).getParent());
        Files.writeString(telas.resolve(nome), conteudo);
    }

    private HttpResponse<String> abrir(String caminho, String... cabecalhos) throws Exception {
        HttpRequest.Builder pedido = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + caminho));
        if (cabecalhos.length > 0) pedido.headers(cabecalhos);
        try (HttpClient http = HttpClient.newHttpClient()) {
            return http.send(pedido.build(), HttpResponse.BodyHandlers.ofString());
        }
    }

    @Test
    void paginasSaoConferidasACadaAbertura() throws Exception {
        for (String caminho : new String[] {"/", "/vendas/", "/vendas/?aberto=1", "/favicon.png?v=2"}) {
            HttpResponse<String> resposta = abrir(caminho);
            assertThat(resposta.statusCode()).as(caminho).isEqualTo(200);
            assertThat(resposta.headers().firstValue("Cache-Control")).as(caminho).hasValue("no-cache");
        }
        // Sem mudança, o servidor só confirma: a página não é baixada de novo.
        String alteradaEm = abrir("/vendas/").headers().firstValue("Last-Modified").orElseThrow();
        assertThat(abrir("/vendas/", "If-Modified-Since", alteradaEm).statusCode()).isEqualTo(304);
    }

    @Test
    void codigoComNomeProprioFicaGuardado() throws Exception {
        HttpResponse<String> resposta = abrir("/_next/static/chunks/a1b2.js");
        assertThat(resposta.body()).isEqualTo("codigo");
        assertThat(resposta.headers().firstValue("Cache-Control").orElse("")).contains("max-age=31536000", "immutable");
        assertThat(abrir("/_next/static/chunks/nao-existe.js").statusCode()).isEqualTo(404);
    }
}
