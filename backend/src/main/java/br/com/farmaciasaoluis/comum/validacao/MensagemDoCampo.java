package br.com.farmaciasaoluis.comum.validacao;

import java.lang.annotation.Annotation;
import java.lang.reflect.RecordComponent;
import java.util.List;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.exc.InvalidFormatException;

/** Mensagem da regra de um campo que chegou com valor do tipo errado (ver TratadorDeErros.unreadable). */
public final class MensagemDoCampo {

    /** Regras que já dizem o formato esperado, na ordem de preferência. */
    private static final List<String> REGRAS = List.of("Range", "Valor", "DataValida", "Digitos", "UmDe", "Pattern", "NotEmpty", "Size", "NotNull", "NotBlank");

    private MensagemDoCampo() {
    }

    public static String de(JacksonException erro) {
        Object valor = erro instanceof InvalidFormatException formato ? formato.getValue() : null;
        boolean vazio = valor instanceof String texto && texto.isBlank();
        List<JacksonException.Reference> caminho = erro.getPath();
        for (int i = caminho.size() - 1; i >= 0; i--) {
            JacksonException.Reference parte = caminho.get(i);
            if (parte.getPropertyName() == null) continue;
            Object origem = parte.from();
            Class<?> classe = origem instanceof Class<?> c ? c : origem == null ? null : origem.getClass();
            if (classe == null || !classe.isRecord()) return null;
            for (RecordComponent componente : classe.getRecordComponents()) {
                if (componente.getName().equals(parte.getPropertyName())) return mensagem(componente, vazio);
            }
            return null;
        }
        return null;
    }

    /** Para um parâmetro da URL que não deu para converter (ex.: limit=abc). */
    public static String doCampo(RecordComponent componente) {
        return componente == null ? null : mensagem(componente, false);
    }

    /** A mensagem da primeira regra que diz o formato; para um valor vazio, a de "Informe...". */
    private static String mensagem(RecordComponent componente, boolean vazio) {
        List<String> regras = vazio ? List.of("NotNull", "NotEmpty", "NotBlank") : REGRAS;
        for (String regra : regras) {
            for (Annotation anotacao : OrdemDosCampos.anotacoes(componente)) {
                if (!anotacao.annotationType().getSimpleName().equals(regra)) continue;
                if (anotacao instanceof DataValida data) return data.campo() + " está em formato inválido.";
                try {
                    return (String) anotacao.annotationType().getMethod("message").invoke(anotacao);
                } catch (ReflectiveOperationException e) {
                    return null;
                }
            }
        }
        return null;
    }
}
