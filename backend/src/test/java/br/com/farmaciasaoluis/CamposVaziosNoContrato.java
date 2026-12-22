package br.com.farmaciasaoluis;

import java.lang.reflect.RecordComponent;
import java.util.Collection;
import java.util.Map;

import org.jspecify.annotations.Nullable;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Só nos testes: confere cada resposta da API. Um campo que saiu null precisa estar marcado com @Nullable no Response,
 * porque o frontend confia nisso (o contrato diz que os outros campos vêm sempre preenchidos).
 */
@ControllerAdvice
class CamposVaziosNoContrato implements ResponseBodyAdvice<Object> {

    @Override
    public boolean supports(MethodParameter retorno, Class<? extends HttpMessageConverter<?>> conversor) {
        return true;
    }

    @Override
    public @Nullable Object beforeBodyWrite(@Nullable Object corpo, MethodParameter retorno, MediaType tipo,
                                            Class<? extends HttpMessageConverter<?>> conversor, ServerHttpRequest pedido,
                                            ServerHttpResponse resposta) {
        conferir(corpo);
        return corpo;
    }

    private static void conferir(@Nullable Object valor) {
        if (valor instanceof Collection<?> lista) lista.forEach(CamposVaziosNoContrato::conferir);
        else if (valor instanceof Map<?, ?> mapa) mapa.values().forEach(CamposVaziosNoContrato::conferir);
        else if (valor instanceof Record registro) conferirCampos(registro);
    }

    private static void conferirCampos(Record registro) {
        boolean omiteVazios = registro.getClass().isAnnotationPresent(JsonInclude.class);
        for (RecordComponent campo : registro.getClass().getRecordComponents()) {
            Object valor = ler(campo, registro);
            boolean podeSerNull = omiteVazios || campo.getAnnotatedType().isAnnotationPresent(Nullable.class)
                || campo.getAccessor().isAnnotationPresent(JsonInclude.class);
            if (valor == null && !podeSerNull) {
                throw new IllegalStateException("Marque com @Nullable: " + registro.getClass().getName() + "." + campo.getName());
            }
            conferir(valor);
        }
    }

    private static Object ler(RecordComponent campo, Record registro) {
        try {
            campo.getAccessor().setAccessible(true);
            return campo.getAccessor().invoke(registro);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
