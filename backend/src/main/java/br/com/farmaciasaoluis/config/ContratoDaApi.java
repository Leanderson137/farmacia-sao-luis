package br.com.farmaciasaoluis.config;

import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.jspecify.annotations.Nullable;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.providers.ObjectMapperProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import io.swagger.v3.core.jackson.ModelResolver;
import io.swagger.v3.core.jackson.TypeNameResolver;
import io.swagger.v3.oas.models.media.Schema;

/**
 * Deixa a documentação da API exata o bastante para o frontend gerar os seus tipos a partir dela
 * (frontend/contrato/openapi.json → "npm run tipos"):
 * <ul>
 *   <li>records de dentro de outro levam o nome dos dois (NotaEntradaRequest.Item → NotaEntradaRequestItem);</li>
 *   <li>nas respostas, todo campo vem sempre, e só os marcados com @Nullable podem ser null;</li>
 *   <li>nos pedidos, campo sem @NotNull/@NotBlank pode faltar ou ser null, e número pode vir como texto ("12,50").</li>
 * </ul>
 */
@Configuration
public class ContratoDaApi {

    /** Nome no contrato → a classe que ele descreve. */
    private final Map<String, Class<?>> classes = new ConcurrentHashMap<>();

    @Bean
    ModelResolver nomesDoContrato(ObjectMapperProvider provider) {
        ModelResolver resolver = new ModelResolver(provider.jsonMapper(), new TypeNameResolver() {
            @Override
            protected String getNameOfClass(Class<?> classe) {
                String nome = nome(classe);
                classes.put(nome, classe);
                return nome;
            }
        });
        return resolver.openapi31(true);
    }

    @Bean
    OpenApiCustomizer camposDoContrato() {
        return api -> {
            if (api.getComponents() == null || api.getComponents().getSchemas() == null) return;
            api.getComponents().getSchemas().replaceAll((nome, schema) -> semInterface(schema));
            api.getComponents().getSchemas().forEach((nome, schema) -> {
                Class<?> classe = classes.get(nome);
                if (classe == null || !classe.isRecord() || schema.getProperties() == null) return;
                if (nome.contains("Request")) descreverPedido(schema);
                else descreverResposta(classe, schema);
            });
        };
    }

    /** Um record que implementa uma interface vem como "a interface + os campos"; para as telas bastam os campos. */
    private static Schema<?> semInterface(Schema<?> schema) {
        if (schema.getProperties() != null || schema.getAllOf() == null) return schema;
        return schema.getAllOf().stream().filter(parte -> parte.getProperties() != null).findFirst().orElse(schema);
    }

    static String nome(Class<?> classe) {
        Class<?> dono = classe.getDeclaringClass();
        return dono != null && dono.isRecord() ? nome(dono) + classe.getSimpleName() : classe.getSimpleName();
    }

    private static void descreverPedido(Schema<?> schema) {
        List<String> obrigatorios = schema.getRequired() == null ? List.of() : schema.getRequired();
        schema.getProperties().replaceAll((campo, valor) -> {
            Set<String> tipos = valor.getTypes();
            if (tipos != null && (tipos.contains("number") || tipos.contains("integer"))) aceitar(valor, "string");
            return obrigatorios.contains(campo) ? valor : anulavel(valor);
        });
    }

    private static void descreverResposta(Class<?> classe, Schema<?> schema) {
        List<String> obrigatorios = new ArrayList<>();
        for (RecordComponent campo : campos(classe)) {
            String nome = nomeNoJson(campo);
            Schema<?> valor = schema.getProperties().get(nome);
            if (valor == null) continue;
            if (!omitidoQuandoVazio(campo)) obrigatorios.add(nome);
            if (campo.getAnnotatedType().isAnnotationPresent(Nullable.class)) schema.getProperties().put(nome, anulavel(valor));
        }
        schema.setRequired(obrigatorios);
    }

    /** Os campos como saem no JSON: os de um record @JsonUnwrapped sobem para o de fora. */
    private static List<RecordComponent> campos(Class<?> classe) {
        List<RecordComponent> campos = new ArrayList<>();
        for (RecordComponent campo : classe.getRecordComponents()) {
            if (campo.getAccessor().isAnnotationPresent(JsonUnwrapped.class)) campos.addAll(campos(campo.getType()));
            else campos.add(campo);
        }
        return campos;
    }

    private static String nomeNoJson(RecordComponent campo) {
        JsonProperty nome = campo.getAccessor().getAnnotation(JsonProperty.class);
        return nome == null || nome.value().isEmpty() ? campo.getName() : nome.value();
    }

    private static boolean omitidoQuandoVazio(RecordComponent campo) {
        JsonInclude regra = campo.getAccessor().getAnnotation(JsonInclude.class);
        if (regra == null) regra = campo.getDeclaringRecord().getAnnotation(JsonInclude.class);
        return regra != null && regra.value() == JsonInclude.Include.NON_NULL;
    }

    private static Schema<?> anulavel(Schema<?> valor) {
        if (valor.get$ref() != null) {
            Schema<Object> nulo = new Schema<>();
            nulo.addType("null");
            Schema<Object> referencia = new Schema<>();
            referencia.set$ref(valor.get$ref());
            Schema<Object> opcional = new Schema<>();
            opcional.setAnyOf(List.of(referencia, nulo));
            return opcional;
        }
        aceitar(valor, "null");
        return valor;
    }

    private static void aceitar(Schema<?> valor, String tipo) {
        if (valor.getTypes() == null) return;
        Set<String> tipos = new LinkedHashSet<>(valor.getTypes());
        tipos.add(tipo);
        valor.setTypes(tipos);
    }
}
