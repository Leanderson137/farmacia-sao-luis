package br.com.farmaciasaoluis.anvisa;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import br.com.farmaciasaoluis.comum.util.Textos;

/** Limpeza dos textos e números que vêm nas planilhas da CMED e no CSV da ANVISA. */
public final class TextosDaTabela {

    private static final Pattern INICIO_DE_PALAVRA = Pattern.compile("(^|[\\s(+/-])(\\p{L})", Pattern.UNICODE_CHARACTER_CLASS);

    private TextosDaTabela() {
    }

    public static String semAcentos(String valor) {
        return Normalizer.normalize(valor, Normalizer.Form.NFD).replaceAll("[\\u0300-\\u036f]", "");
    }

    /** Para comparar nomes de colunas: sem acentos, maiúsculo e sem espaços ("Código GGREM" = "CODIGOGGREM"). */
    public static String chave(Object valor) {
        return semAcentos(valor == null ? "" : Textos.de(valor)).toUpperCase(Locale.ROOT).replaceAll("(?U)\\s+", "");
    }

    /** Texto da célula sem espaços repetidos; vazio ou "-" vira null. */
    public static String limpo(Object valor) {
        if (valor == null) return null;
        String texto = Textos.aparar((valor instanceof String s ? s : Textos.de(valor)).replaceAll("(?U)\\s+", " "));
        return texto.isEmpty() || texto.matches("^-+$") ? null : texto;
    }

    /** "1.234,56*" → 1234.56; "-" ou vazio → null. */
    public static BigDecimal numero(Object valor) {
        if (valor instanceof BigDecimal numero) return numero;
        String texto = limpo(valor);
        if (texto == null) return null;
        texto = texto.replaceAll("[*\\s]", "");
        if (texto.isEmpty()) return null;
        try {
            return new BigDecimal(texto.replace(".", "").replaceFirst(",", "."));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static boolean sim(Object valor) {
        return "SIM".equals(chave(valor));
    }

    /** Alíquota como aparece no nome das colunas da CMED: 20 → "20", 17.5 → "17,5". */
    public static String aliquota(BigDecimal taxa) {
        return Textos.de(taxa).replace(".", ",");
    }

    /** "DIPIRONA SÓDICA" → "Dipirona Sódica". */
    public static String iniciaisMaiusculas(String valor) {
        Matcher m = INICIO_DE_PALAVRA.matcher(valor.toLowerCase(Locale.ROOT));
        StringBuilder saida = new StringBuilder();
        while (m.find()) m.appendReplacement(saida, Matcher.quoteReplacement(m.group(1) + m.group(2).toUpperCase(Locale.ROOT)));
        m.appendTail(saida);
        return saida.toString();
    }
}
