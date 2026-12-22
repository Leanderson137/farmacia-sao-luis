package br.com.farmaciasaoluis.comum.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** Datas no formato que as telas e o banco usam (AAAA-MM-DD), sempre no fuso da farmácia. */
public final class Datas {

    /** O fuso da farmácia. O dia vira à meia-noite daqui: em UTC ele viraria às 21h, e a venda da noite cairia no dia seguinte. */
    public static final ZoneId FUSO = ZoneId.of("America/Fortaleza");

    private Datas() {
    }

    /** A data de hoje na farmácia. */
    public static String hoje() {
        return LocalDate.now(FUSO).toString();
    }

    /** O dia, na farmácia, em que um instante aconteceu. */
    public static LocalDate dia(Instant instante) {
        return instante.atZone(FUSO).toLocalDate();
    }

    /** Só a data (AAAA-MM-DD) de um texto que pode vir com hora; null continua null. */
    public static String dia(String texto) {
        if (texto == null) return null;
        return texto.length() > 10 ? texto.substring(0, 10) : texto;
    }

    /** Soma dias a uma data (AAAA-MM-DD). */
    public static String somaDias(String data, long dias) {
        return LocalDate.parse(data.substring(0, 10)).plusDays(dias).toString();
    }

    /**
     * Soma meses sem "encostar" no fim do mês: o que sobra passa para o mês seguinte
     * (31/01 + 1 mês = 03/03 em ano não bissexto). É a regra usada nas parcelas e nos gastos fixos.
     */
    public static String somaMeses(String data, int meses) {
        LocalDate dia = LocalDate.parse(data);
        LocalDate primeiroDoMes = dia.withDayOfMonth(1).plusMonths(meses);
        return primeiroDoMes.plusDays(dia.getDayOfMonth() - 1L).toString();
    }
}
