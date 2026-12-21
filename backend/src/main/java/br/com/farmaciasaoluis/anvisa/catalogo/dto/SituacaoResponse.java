package br.com.farmaciasaoluis.anvisa.catalogo.dto;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonInclude;

/** Situação das tabelas importadas: a última importação de cada uma (null se nunca foi importada). */
public record SituacaoResponse(Importacao cmedPrices, Importacao anvisaRegistrations) {

    /** withPmc: quantas apresentações têm PMC (só na lista de preços). */
    public record Importacao(String kind, String fileName, Integer rowCount, String publishedAt, Double icmsRate, Instant importedAt,
                             @JsonInclude(JsonInclude.Include.NON_NULL) Integer withPmc) {

        public Importacao comPmc(Integer quantidade) {
            return new Importacao(kind, fileName, rowCount, publishedAt, icmsRate, importedAt, quantidade);
        }
    }
}
