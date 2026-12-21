package br.com.farmaciasaoluis.config;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import br.com.farmaciasaoluis.comum.util.Numeros;
import jakarta.validation.constraints.NotNull;
import tools.jackson.core.JsonGenerator;
import tools.jackson.core.JsonParser;
import tools.jackson.core.JsonToken;
import tools.jackson.databind.BeanProperty;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.JacksonModule;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.module.SimpleModule;

/**
 * Formato do JSON da API, igual ao que as telas sempre receberam:
 * <ul>
 *   <li>números inteiros sem ".0" (230, e não 230.0);</li>
 *   <li>datas e horas em UTC com milissegundos ("2026-12-18T15:02:52.811Z");</li>
 *   <li>textos recebidos sem espaços nas pontas, e texto vazio vira null;</li>
 *   <li>valores em reais aceitos também no formato brasileiro ("12,50" ou "R$ 1.234,50").</li>
 * </ul>
 */
@Configuration
public class JacksonConfig {

    private static final DateTimeFormatter ISO_MILISSEGUNDOS =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC);
    private static final Pattern NUMERO_SIMPLES = Pattern.compile("^-?\\d+(\\.\\d+)?$");

    @Bean
    JacksonModule formatoDaApi() {
        return modulo();
    }

    /** O mesmo formato, para quem grava JSON fora das respostas (ex.: a auditoria). */
    public static JacksonModule modulo() {
        SimpleModule module = new SimpleModule("formato-da-api");
        ValueSerializer<Double> decimal = new ValueSerializer<>() {
            @Override
            public void serialize(Double valor, JsonGenerator gerador, SerializationContext contexto) {
                if (valor.isNaN() || valor.isInfinite()) gerador.writeNull();
                else if (valor == Math.rint(valor) && Math.abs(valor) < 9.007199254740992E15) gerador.writeNumber(valor.longValue());
                else gerador.writeNumber(valor);
            }
        };
        module.addSerializer(Double.class, decimal);
        module.addSerializer(Double.TYPE, decimal);
        module.addSerializer(Instant.class, new ValueSerializer<>() {
            @Override
            public void serialize(Instant valor, JsonGenerator gerador, SerializationContext contexto) {
                gerador.writeString(ISO_MILISSEGUNDOS.format(valor));
            }
        });
        module.addDeserializer(String.class, new ValueDeserializer<>() {
            @Override
            public String deserialize(JsonParser leitor, DeserializationContext contexto) {
                if (!leitor.currentToken().isScalarValue()) return (String) contexto.handleUnexpectedToken(String.class, leitor);
                String texto = leitor.getValueAsString();
                if (texto == null) return null;
                texto = texto.strip();
                return texto.isEmpty() ? null : texto;
            }
        });
        module.addDeserializer(Double.class, new Decimal(null));
        module.addDeserializer(BigDecimal.class, new ValueDeserializer<BigDecimal>() {
            @Override
            public BigDecimal deserialize(JsonParser leitor, DeserializationContext contexto) {
                return decimalBrasileiro(leitor, contexto, false);
            }
        });
        module.addDeserializer(Integer.class, new Inteiro(null));
        module.addDeserializer(Boolean.class, new ValueDeserializer<>() {
            @Override
            public Boolean deserialize(JsonParser leitor, DeserializationContext contexto) {
                return simOuNao(leitor);
            }
        });
        return module;
    }

    /**
     * Sim/não como as telas sempre mandaram: true, "true", 1 e "1" são sim; vazio é "não informado" (null);
     * qualquer outro valor é não.
     */
    private static Boolean simOuNao(JsonParser leitor) {
        JsonToken token = leitor.currentToken();
        if (token == JsonToken.VALUE_TRUE) return true;
        if (token == JsonToken.VALUE_FALSE) return false;
        if (token == JsonToken.VALUE_NUMBER_INT || token == JsonToken.VALUE_NUMBER_FLOAT) return leitor.getDoubleValue() == 1;
        if (token == JsonToken.VALUE_STRING) {
            String texto = leitor.getString();
            if (texto.isEmpty()) return null;
            return "true".equals(texto) || "1".equals(texto);
        }
        leitor.skipChildren();
        return false;
    }

    /**
     * Número inteiro: aceita 5, 5.0 e "5". Valor com casas decimais, fora do limite ou que não é número é recusado
     * (a resposta usa a mensagem da regra do campo). Texto vazio é "não informado", ou erro se o campo é obrigatório (@NotNull).
     */
    private static final class Inteiro extends ValueDeserializer<Integer> {
        private final BeanProperty campo;

        Inteiro(BeanProperty campo) {
            this.campo = campo;
        }

        @Override
        public ValueDeserializer<?> createContextual(DeserializationContext contexto, BeanProperty campo) {
            return new Inteiro(campo);
        }

        @Override
        public Integer deserialize(JsonParser leitor, DeserializationContext contexto) {
            JsonToken token = leitor.currentToken();
            double numero;
            String texto;
            if (token == JsonToken.VALUE_NUMBER_INT || token == JsonToken.VALUE_NUMBER_FLOAT) {
                numero = leitor.getDoubleValue();
                texto = leitor.getString();
            } else if (token == JsonToken.VALUE_STRING) {
                texto = leitor.getString().strip();
                if (texto.isEmpty()) {
                    boolean obrigatorio = campo != null && campo.getAnnotation(NotNull.class) != null;
                    return obrigatorio ? (Integer) contexto.handleWeirdStringValue(Integer.class, texto, "campo obrigatório") : null;
                }
                numero = Numeros.de(texto);
            } else {
                return (Integer) contexto.handleUnexpectedToken(Integer.class, leitor);
            }
            if (!Double.isFinite(numero) || numero != Math.rint(numero) || numero < Integer.MIN_VALUE || numero > Integer.MAX_VALUE) {
                return (Integer) contexto.handleWeirdStringValue(Integer.class, texto, "não é um número inteiro");
            }
            return (int) numero;
        }
    }

    /** Valor decimal; texto vazio é "não informado", ou erro se o campo é obrigatório (@NotNull). */
    private static final class Decimal extends ValueDeserializer<Double> {
        private final BeanProperty campo;

        Decimal(BeanProperty campo) {
            this.campo = campo;
        }

        @Override
        public ValueDeserializer<?> createContextual(DeserializationContext contexto, BeanProperty campo) {
            return new Decimal(campo);
        }

        @Override
        public Double deserialize(JsonParser leitor, DeserializationContext contexto) {
            BigDecimal valor = decimalBrasileiro(leitor, contexto, campo != null && campo.getAnnotation(NotNull.class) != null);
            return valor == null ? null : valor.doubleValue();
        }
    }

    /** Número JSON ou texto: "12.5", "12,50", "1.234,50" e "R$ 12,50". Texto vazio vira null (ou erro, se obrigatório). */
    private static BigDecimal decimalBrasileiro(JsonParser leitor, DeserializationContext contexto, boolean obrigatorio) {
        JsonToken token = leitor.currentToken();
        if (token == JsonToken.VALUE_NUMBER_INT || token == JsonToken.VALUE_NUMBER_FLOAT) return leitor.getDecimalValue();
        if (token != JsonToken.VALUE_STRING) return (BigDecimal) contexto.handleUnexpectedToken(BigDecimal.class, leitor);
        String texto = leitor.getString().strip().replaceFirst("^R\\$\\s*", "");
        if (texto.isEmpty()) {
            return obrigatorio ? (BigDecimal) contexto.handleWeirdStringValue(BigDecimal.class, texto, "campo obrigatório") : null;
        }
        if (!NUMERO_SIMPLES.matcher(texto).matches()) texto = texto.replace(".", "").replaceFirst(",", ".");
        try {
            return new BigDecimal(texto);
        } catch (NumberFormatException e) {
            return (BigDecimal) contexto.handleWeirdStringValue(BigDecimal.class, texto, "valor inválido");
        }
    }
}
