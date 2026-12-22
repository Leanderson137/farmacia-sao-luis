package br.com.farmaciasaoluis.anvisa.catalogo.dto;

import java.math.BigDecimal;
import java.time.Instant;

import org.jspecify.annotations.Nullable;

import com.fasterxml.jackson.annotation.JsonInclude;

/** Situação das tabelas importadas: a última importação de cada uma (null se nunca foi importada). */
public record SituacaoResponse(@Nullable Importacao cmedPrices, @Nullable Importacao anvisaRegistrations) {

    /** withPmc: quantas apresentações têm PMC (só na lista de preços). */
    public record Importacao(String kind, @Nullable String fileName, Integer rowCount, @Nullable String publishedAt, @Nullable BigDecimal icmsRate, Instant importedAt,
                             @JsonInclude(JsonInclude.Include.NON_NULL) Integer withPmc) {

        public Importacao comPmc(Integer quantidade) {
            return new Importacao(kind, fileName, rowCount, publishedAt, icmsRate, importedAt, quantidade);
        }
    }
}
