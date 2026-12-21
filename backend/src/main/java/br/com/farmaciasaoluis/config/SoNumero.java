package br.com.farmaciasaoluis.config;

import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.ValueDeserializer;

/**
 * Para campos que precisam chegar como número no JSON (ex.: a quantidade no caixa): texto, lista ou objeto
 * viram NaN, e a regra de negócio responde a mensagem certa. Uso: @JsonDeserialize(using = SoNumero.class).
 */
public class SoNumero extends ValueDeserializer<Double> {

    @Override
    public Double deserialize(JsonParser leitor, DeserializationContext contexto) {
        JsonToken token = leitor.currentToken();
        if (token == JsonToken.VALUE_NUMBER_INT || token == JsonToken.VALUE_NUMBER_FLOAT) return leitor.getDoubleValue();
        leitor.skipChildren();
        return Double.NaN;
    }
}
