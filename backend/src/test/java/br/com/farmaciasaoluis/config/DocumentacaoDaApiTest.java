package br.com.farmaciasaoluis.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Resumos das operações na documentação da API. */
class DocumentacaoDaApiTest {

    @Test
    void transformaONomeDoMetodoEmFrase() {
        assertThat(DocumentacaoDaApi.frase("registrarRecebimento")).isEqualTo("Registrar recebimento");
        assertThat(DocumentacaoDaApi.frase("listar")).isEqualTo("Listar");
        assertThat(DocumentacaoDaApi.frase("fazerAgora")).isEqualTo("Fazer agora");
    }
}
