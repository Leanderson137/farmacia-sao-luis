package br.com.farmaciasaoluis.comum.util;

/** Texto como as telas e as planilhas mandam: espaços sobrando, números sem ".0" e códigos com pontuação. */
public final class Textos {

    private Textos() {
    }

    /** Tira os espaços do começo e do fim, incluindo o espaço não separável (comum em planilhas). */
    public static String aparar(String valor) {
        int inicio = 0;
        int fim = valor.length();
        while (inicio < fim && espaco(valor.charAt(inicio))) inicio++;
        while (fim > inicio && espaco(valor.charAt(fim - 1))) fim--;
        return valor.substring(inicio, fim);
    }

    /** O valor como texto; número inteiro sem casas (1.0 vira "1"). */
    public static String de(Object valor) {
        if (valor == null) return "null";
        if (valor instanceof Double numero) return Numeros.texto(numero);
        if (valor instanceof Float numero) return Numeros.texto(numero);
        return valor.toString();
    }

    /** Só os números do texto ("12.345-6" vira "123456"); null se não sobrar nenhum. */
    public static String somenteNumeros(String texto) {
        if (texto == null) return null;
        String numeros = texto.replaceAll("\\D", "");
        return numeros.isEmpty() ? null : numeros;
    }

    private static boolean espaco(char c) {
        return c == ' ' || c == '\t' || c == '\n' || c == '\r' || c == '\u000B' || c == '\f' || c == '\u00A0'
            || c == '\u1680' || (c >= '\u2000' && c <= '\u200A') || c == '\u2028' || c == '\u2029' || c == '\u202F'
            || c == '\u205F' || c == '\u3000' || c == '\uFEFF';
    }
}
