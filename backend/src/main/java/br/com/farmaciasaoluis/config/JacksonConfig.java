package br.com.farmaciasaoluis.config;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.regex.Pattern;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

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
        module.addSerializer(BigDecimal.class, new ValueSerializer<>() {
            @Override
            public void serialize(BigDecimal valor, JsonGenerator gerador, SerializationContext contexto) {
                BigDecimal enxuto = valor.stripTrailingZeros();
                gerador.writeNumber(enxuto.scale() < 0 ? enxuto.setScale(0) : enxuto);
            }
        });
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
        module.addDeserializer(BigDecimal.class, new Decimal(false));
        module.addDeserializer(Integer.class, new Inteiro(false));
        return module;
    }

    /** O campo é obrigatório (@NotNull)? Nele, texto vazio é erro; nos outros, é "não informado" (null). */
    private static boolean obrigatorio(BeanProperty campo) {
        return campo != null && campo.getAnnotation(NotNull.class) != null;
    }

    /**
     * Número inteiro: aceita 5, 5.0 e "5". Com casas decimais, fora do limite ou que não é número é recusado
     * (a resposta usa a mensagem da regra do campo).
     */
    private static final class Inteiro extends ValueDeserializer<Integer> {
        private final boolean obrigatorio;

        Inteiro(boolean obrigatorio) {
            this.obrigatorio = obrigatorio;
        }

        @Override
        public ValueDeserializer<?> createContextual(DeserializationContext contexto, BeanProperty campo) {
            return new Inteiro(obrigatorio(campo));
        }

        @Override
        public Integer deserialize(JsonParser leitor, DeserializationContext contexto) {
            BigDecimal numero = ler(leitor, contexto, Integer.class, obrigatorio, false);
            if (numero == null) return null;
            try {
                return numero.intValueExact();
            } catch (ArithmeticException e) {
                return (Integer) contexto.handleWeirdStringValue(Integer.class, numero.toString(), "não é um número inteiro");
            }
        }
    }

    /** Valor decimal: número JSON ou texto, também no formato brasileiro ("12.5", "12,50", "1.234,50" e "R$ 12,50"). */
    private static final class Decimal extends ValueDeserializer<BigDecimal> {
        private final boolean obrigatorio;

        Decimal(boolean obrigatorio) {
            this.obrigatorio = obrigatorio;
        }

        @Override
        public ValueDeserializer<?> createContextual(DeserializationContext contexto, BeanProperty campo) {
            return new Decimal(obrigatorio(campo));
        }

        @Override
        public BigDecimal deserialize(JsonParser leitor, DeserializationContext contexto) {
            return ler(leitor, contexto, BigDecimal.class, obrigatorio, true);
        }
    }

    private static BigDecimal ler(JsonParser leitor, DeserializationContext contexto, Class<?> tipo, boolean obrigatorio, boolean brasileiro) {
        JsonToken token = leitor.currentToken();
        if (token == JsonToken.VALUE_NUMBER_INT || token == JsonToken.VALUE_NUMBER_FLOAT) return leitor.getDecimalValue();
        if (token != JsonToken.VALUE_STRING) {
            contexto.handleUnexpectedToken(tipo, leitor);
            return null;
        }
        String texto = leitor.getString().strip();
        if (brasileiro) texto = texto.replaceFirst("^R\\$\\s*", "");
        if (texto.isEmpty()) {
            if (obrigatorio) contexto.handleWeirdStringValue(tipo, texto, "campo obrigatório");
            return null;
        }
        if (brasileiro && !NUMERO_SIMPLES.matcher(texto).matches()) texto = texto.replace(".", "").replaceFirst(",", ".");
        try {
            return new BigDecimal(texto);
        } catch (NumberFormatException e) {
            contexto.handleWeirdStringValue(tipo, texto, "valor inválido");
            return null;
        }
    }
}
