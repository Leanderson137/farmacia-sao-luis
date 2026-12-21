package br.com.farmaciasaoluis.comum.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Conversão e arredondamento de números (preços, custos, quantidades).
 * Os resultados são os mesmos do sistema anterior, para que totais e saldos não mudem de um centavo.
 */
public final class Numeros {

    private static final double MAIOR_INTEIRO_EXATO = 9007199254740991d;

    private Numeros() {
    }

    /** Converte o valor recebido em número: null e "" viram 0; texto que não é número vira NaN. */
    public static double de(Object valor) {
        if (valor == null) return 0;
        if (valor instanceof Number numero) return numero.doubleValue();
        if (valor instanceof Boolean logico) return logico ? 1 : 0;
        String texto = Textos.aparar(valor.toString());
        if (texto.isEmpty()) return 0;
        try {
            if (texto.matches("[+-]?(\\d+\\.?\\d*|\\.\\d+)([eE][+-]?\\d+)?")) return Double.parseDouble(texto);
            if (texto.matches("0[xX][0-9a-fA-F]+")) return Long.parseLong(texto.substring(2), 16);
            if (texto.equals("Infinity") || texto.equals("+Infinity")) return Double.POSITIVE_INFINITY;
            if (texto.equals("-Infinity")) return Double.NEGATIVE_INFINITY;
        } catch (NumberFormatException e) {
            // não é número: cai no NaN abaixo
        }
        return Double.NaN;
    }

    /** Arredonda para o inteiro mais próximo; o meio (x,5) sobe. */
    public static double arredondar(double valor) {
        if (!Double.isFinite(valor)) return valor;
        return Math.floor(valor + 0.5);
    }

    /** Arredonda para a quantidade de casas decimais informada (2 para preços, 4 para custos). */
    public static double casas(double valor, int casas) {
        if (!Double.isFinite(valor)) return valor;
        double fator = Math.pow(10, casas);
        return arredondar(valor * fator) / fator;
    }

    /** Igual ao {@link #casas(double, int)}, mas null continua null (campo que não veio). */
    public static Double casas(Double valor, int casas) {
        return valor == null ? null : casas(valor.doubleValue(), casas);
    }

    /** Arredonda para 2 casas (centavos). null continua null. */
    public static Double centavos(Double valor) {
        return casas(valor, 2);
    }

    /** O valor em centavos inteiros (12,345 vira 1235); valor inválido vira 0. */
    public static long paraCentavos(Object valor) {
        double numero = de(valor);
        return Double.isFinite(numero) ? (long) arredondar(numero * 100) : 0;
    }

    /** Centavos de volta para texto com 2 casas (1235 vira "12.35"). */
    public static String deCentavos(long centavos) {
        return formatar(centavos / 100.0, 2);
    }

    /** Texto com a quantidade exata de casas decimais (12.5 com 2 casas vira "12.50"). */
    public static String formatar(double valor, int casas) {
        if (!Double.isFinite(valor)) return String.valueOf(valor);
        return new BigDecimal(valor).setScale(casas, RoundingMode.HALF_UP).toPlainString();
    }

    /** Se é um número inteiro que cabe sem perder precisão. */
    public static boolean inteiroSeguro(double valor) {
        return Double.isFinite(valor) && Math.floor(valor) == valor && Math.abs(valor) <= MAIOR_INTEIRO_EXATO;
    }

    /** O número como texto, sem ".0" quando é inteiro (10 e não 10.0). */
    public static String texto(double valor) {
        if (Double.isNaN(valor)) return "NaN";
        if (Double.isInfinite(valor)) return valor > 0 ? "Infinity" : "-Infinity";
        if (valor == Math.rint(valor) && Math.abs(valor) < 1e21) return BigDecimal.valueOf(valor).toBigInteger().toString();
        return new BigDecimal(Double.toString(valor)).stripTrailingZeros().toPlainString();
    }
}
