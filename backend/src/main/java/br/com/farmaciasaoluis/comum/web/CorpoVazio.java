package br.com.farmaciasaoluis.comum.web;

import java.lang.reflect.Type;

import org.springframework.core.MethodParameter;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.RequestBodyAdviceAdapter;

import tools.jackson.databind.json.JsonMapper;

/**
 * Requisição sem corpo é tratada como um formulário vazio ({}), para a validação responder
 * "Informe o nome..." em vez de um erro genérico.
 */
@ControllerAdvice
class CorpoVazio extends RequestBodyAdviceAdapter {

    private final JsonMapper json;

    CorpoVazio(JsonMapper json) {
        this.json = json;
    }

    @Override
    public boolean supports(MethodParameter parametro, Type tipo, Class<? extends HttpMessageConverter<?>> conversor) {
        return parametro.getParameterType().isRecord();
    }

    @Override
    public Object handleEmptyBody(Object corpo, HttpInputMessage mensagem, MethodParameter parametro, Type tipo,
                                  Class<? extends HttpMessageConverter<?>> conversor) {
        return corpo != null ? corpo : json.readValue("{}", json.constructType(tipo));
    }
}
