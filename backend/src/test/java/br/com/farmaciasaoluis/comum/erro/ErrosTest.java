package br.com.farmaciasaoluis.comum.erro;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import br.com.farmaciasaoluis.comum.web.MensagemResponse;

/** O que a tela recebe quando algo dá errado do lado do sistema ou do banco. */
class ErrosTest {

    private final TratadorDeErros tratador = new TratadorDeErros(new ErrosDoBanco(List.of()));

    private ResponseEntity<MensagemResponse> comErroDoBanco(String codigo) {
        return tratador.outros(new IllegalStateException("embrulho", new SQLException("detalhe interno do banco", codigo)));
    }

    @Test
    void defeitoDoSistemaNaoMostraODetalheTecnico() {
        ResponseEntity<MensagemResponse> resposta = tratador.outros(new NullPointerException("Cannot invoke \"X.y()\" because \"x\" is null"));
        assertThat(resposta.getStatusCode().value()).isEqualTo(500);
        assertThat(resposta.getBody().message()).startsWith("Algo deu errado no sistema").doesNotContain("null");
        assertThat(comErroDoBanco("42P01").getBody().message()).doesNotContain("detalhe interno");
    }

    @Test
    void bancoDesligadoAvisaParaConferirOPostgres() {
        assertThat(comErroDoBanco("08006").getStatusCode().value()).isEqualTo(503);
        assertThat(tratador.outros(new RuntimeException(new SQLException("Connection is closed"))).getStatusCode().value()).isEqualTo(503);
        ResponseEntity<MensagemResponse> semConexao = tratador.outros(new RuntimeException(new SQLTransientConnectionException("timed out")));
        assertThat(semConexao.getStatusCode().value()).isEqualTo(503);
        assertThat(semConexao.getBody().message()).contains("PostgreSQL");
    }

    @Test
    void cadaRecusaDoBancoTemOSeuCodigo() {
        assertThat(comErroDoBanco("23505").getStatusCode().value()).isEqualTo(409);
        assertThat(comErroDoBanco("23503").getStatusCode().value()).isEqualTo(409);
        assertThat(comErroDoBanco("40P01").getBody().message()).contains("Tente de novo");
        assertThat(comErroDoBanco("22003").getStatusCode().value()).isEqualTo(400);
    }

    @Test
    void asExcecoesDizemOCodigoPeloNome() {
        assertThat(tratador.api(new ApiException("x")).getStatusCode().value()).isEqualTo(400);
        assertThat(tratador.api(new NaoEncontradoException("x")).getStatusCode().value()).isEqualTo(404);
        assertThat(tratador.api(new ConflitoException("x")).getStatusCode().value()).isEqualTo(409);
        assertThat(tratador.api(new FalhaInternaException("x")).getStatusCode().value()).isEqualTo(500);
    }
}
