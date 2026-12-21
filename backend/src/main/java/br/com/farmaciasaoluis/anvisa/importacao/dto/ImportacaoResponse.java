package br.com.farmaciasaoluis.anvisa.importacao.dto;

/** Resultado da importação: a lista de preços da CMED ou os registros da ANVISA. */
public sealed interface ImportacaoResponse {

    /** Lista de preços: quantas apresentações, a data de publicação, a alíquota usada e se a lista tem PMC. */
    record ListaDePrecos(String kind, Integer rows, String publishedAt, Double icmsRate, Boolean hasPmc) implements ImportacaoResponse {
    }

    /** Registros: quantos e quantos estão ativos. */
    record Registros(String kind, Integer rows, Long active) implements ImportacaoResponse {
    }
}
