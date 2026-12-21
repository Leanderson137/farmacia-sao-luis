package br.com.farmaciasaoluis.comum.validacao;

import java.lang.annotation.Annotation;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * Posição de um campo dentro de um Request (record), para mostrar os erros de validação na ordem do formulário.
 * Ex.: em "items[2].quantity", a posição é (lugar de items no record, item 2, lugar de quantity no item).
 */
public final class OrdemDosCampos {

    private OrdemDosCampos() {
    }

    public static List<Integer> posicao(Class<?> tipo, String caminho) {
        List<Integer> posicao = new ArrayList<>();
        Type atual = tipo;
        for (String parte : caminho.split("\\.")) {
            String nome = parte.replaceAll("\\[.*$", "");
            Class<?> classe = atual instanceof ParameterizedType p ? (Class<?>) p.getRawType() : atual instanceof Class<?> c ? c : Object.class;
            RecordComponent[] componentes = classe.getRecordComponents();
            int lugar = Integer.MAX_VALUE;
            Type proximo = Object.class;
            if (componentes != null) {
                for (int i = 0; i < componentes.length; i++) {
                    if (componentes[i].getName().equals(nome)) {
                        lugar = i;
                        proximo = componentes[i].getGenericType();
                    }
                }
            }
            posicao.add(lugar);
            if (parte.contains("[")) {
                posicao.add(Integer.parseInt(parte.replaceAll("^.*\\[(\\d+)].*$", "$1")));
                proximo = proximo instanceof ParameterizedType lista ? lista.getActualTypeArguments()[0] : Object.class;
            }
            atual = proximo;
        }
        return posicao;
    }

    /** O componente do record no fim do caminho (ex.: "items[2].quantity" → quantity do item), ou null. */
    public static RecordComponent componente(Class<?> tipo, String caminho) {
        Type atual = tipo;
        RecordComponent achado = null;
        for (String parte : caminho.split("\\.")) {
            String nome = parte.replaceAll("\\[.*$", "");
            Class<?> classe = atual instanceof ParameterizedType p ? (Class<?>) p.getRawType() : atual instanceof Class<?> c ? c : Object.class;
            achado = null;
            for (RecordComponent c : classe.isRecord() ? classe.getRecordComponents() : new RecordComponent[0]) {
                if (c.getName().equals(nome)) achado = c;
            }
            if (achado == null) return null;
            atual = achado.getGenericType();
            if (parte.contains("[")) atual = atual instanceof ParameterizedType lista ? lista.getActualTypeArguments()[0] : Object.class;
        }
        return achado;
    }

    /** Lugar da regra (@NotBlank, @Size...) entre as anotações do campo: as regras são conferidas na ordem escrita. */
    public static int lugarDaRegra(RecordComponent componente, String regra) {
        if (componente == null || regra == null) return Integer.MAX_VALUE;
        Annotation[] anotacoes = anotacoes(componente);
        for (int i = 0; i < anotacoes.length; i++) {
            if (anotacoes[i].annotationType().getSimpleName().equals(regra)) return i;
        }
        return Integer.MAX_VALUE;
    }

    /** As regras escritas no campo do record (ficam no atributo: @NotNull, @Size... não valem para o componente). */
    static Annotation[] anotacoes(RecordComponent componente) {
        try {
            return componente.getDeclaringRecord().getDeclaredField(componente.getName()).getAnnotations();
        } catch (NoSuchFieldException e) {
            return new Annotation[0];
        }
    }

    public static int comparar(List<Integer> a, List<Integer> b) {
        for (int i = 0; i < Math.min(a.size(), b.size()); i++) {
            int diferenca = Integer.compare(a.get(i), b.get(i));
            if (diferenca != 0) return diferenca;
        }
        return Integer.compare(a.size(), b.size());
    }
}
