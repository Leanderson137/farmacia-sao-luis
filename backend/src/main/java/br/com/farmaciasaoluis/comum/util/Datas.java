package br.com.farmaciasaoluis.comum.util;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/** Datas no formato que as telas e o banco usam (AAAA-MM-DD). */
public final class Datas {

    private Datas() {
    }

    /** A data de hoje em UTC. */
    public static String hojeUtc() {
        return LocalDate.now(ZoneOffset.UTC).toString();
    }

    /** A data de hoje no fuso do computador. */
    public static String hojeLocal() {
        return LocalDate.now().toString();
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

    /** A data (em UTC) de um instante com hora, somando dias. */
    public static String somaDiasUtc(String instante, long dias) {
        return Instant.parse(instante).atZone(ZoneOffset.UTC).toLocalDate().plusDays(dias).toString();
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
