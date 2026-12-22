package br.com.farmaciasaoluis.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.lang.reflect.Parameter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import br.com.farmaciasaoluis.TesteDeApi;
import jakarta.validation.Valid;

/** O contrato da API com o frontend: o que está publicado nas telas é o que o backend entrega. */
class ContratoDaApiTest extends TesteDeApi {

    /** Cópia do contrato guardada no frontend, de onde saem os tipos das telas. */
    private static final Path CONTRATO = Path.of("..", "frontend", "contrato", "openapi.json");

    @DynamicPropertySource
    static void banco(DynamicPropertyRegistry registry) {
        bancoVazio(registry);
    }

    @Autowired
    @Qualifier("requestMappingHandlerMapping")
    RequestMappingHandlerMapping rotas;

    /** Mudou um Request ou Response? Rode "npm run contrato" na raiz: ele atualiza o arquivo e os tipos do frontend. */
    @Test
    void oContratoGuardadoNoFrontendEstaEmDia() throws IOException {
        String atual = json.writerWithDefaultPrettyPrinter().writeValueAsString(ok(get("/docs"))).replace("\r\n", "\n") + "\n";
        if ("sim".equals(System.getenv("ATUALIZAR_CONTRATO"))) {
            Files.createDirectories(CONTRATO.getParent());
            Files.writeString(CONTRATO, atual);
        }
        assertThat(Files.readString(CONTRATO).replace("\r\n", "\n"))
            .as("O contrato mudou: rode \"npm run contrato\" para atualizar os tipos do frontend").isEqualTo(atual);
    }

    /** Sem @Valid as regras escritas no Request são ignoradas. */
    @Test
    void todoPedidoRecebidoEhValidado() {
        List<String> semValid = rotas.getHandlerMethods().values().stream()
            .filter(rota -> rota.getBeanType().getName().startsWith("br.com.farmaciasaoluis"))
            .flatMap(rota -> Stream.of(rota.getMethod().getParameters())
                .filter(parametro -> parametro.isAnnotationPresent(RequestBody.class) && parametro.getType().isRecord())
                .filter(parametro -> !parametro.isAnnotationPresent(Valid.class))
                .map(Parameter::toString))
            .toList();
        assertThat(semValid).isEmpty();
    }
}
