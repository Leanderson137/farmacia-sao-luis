package br.com.farmaciasaoluis.comum.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Contas com dinheiro. Os valores andam pelo sistema em {@link BigDecimal} (reais); somas, rateios e percentuais de
 * uma venda ou de uma conta são feitos em centavos inteiros, para nenhum centavo sobrar ou faltar.
 * O arredondamento é sempre o comercial (meio centavo sobe).
 */
public final class Dinheiro {

    private static final BigDecimal CEM = BigDecimal.valueOf(100);

    private Dinheiro() {
    }

    /** Reais em centavos inteiros (12,345 vira 1235); null vira 0. */
    public static long centavos(BigDecimal reais) {
        return reais == null ? 0 : reais.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact();
    }

    /** Centavos em reais, com 2 casas (1235 vira 12.35). */
    public static BigDecimal reais(long centavos) {
        return BigDecimal.valueOf(centavos, 2);
    }

    /** Preço ou valor com 2 casas; null continua null. */
    public static BigDecimal valor(BigDecimal reais) {
        return casas(reais, 2);
    }

    /** Custo unitário com 4 casas; null continua null. */
    public static BigDecimal custo(BigDecimal reais) {
        return casas(reais, 4);
    }

    /** Quantidade × valor unitário, sem arredondar. */
    public static BigDecimal vezes(BigDecimal unitario, long quantidade) {
        return unitario.multiply(BigDecimal.valueOf(quantidade));
    }

    /** Percentual de um valor em centavos (10% de 890 = 89). */
    public static long percentual(long centavos, BigDecimal percentual) {
        return BigDecimal.valueOf(centavos).multiply(percentual).divide(CEM, 0, RoundingMode.HALF_UP).longValueExact();
    }

    /** Regra de três em centavos: centavos × parte ÷ todo, com o arredondamento comercial. */
    public static long proporcao(long centavos, long parte, long todo) {
        return BigDecimal.valueOf(centavos).multiply(BigDecimal.valueOf(parte))
            .divide(BigDecimal.valueOf(todo), 0, RoundingMode.HALF_UP).longValueExact();
    }

    private static BigDecimal casas(BigDecimal valor, int casas) {
        return valor == null ? null : valor.setScale(casas, RoundingMode.HALF_UP);
    }
}
