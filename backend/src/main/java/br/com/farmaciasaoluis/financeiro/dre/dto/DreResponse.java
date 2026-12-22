package br.com.farmaciasaoluis.financeiro.dre.dto;

import java.math.BigDecimal;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

/** DRE gerencial do período: as linhas (receita, custos, despesas, resultado), os indicadores e o detalhe por conta. */
public record DreResponse(String start, String end, Integer salesCount, List<Linha> lines, Indicadores indicators, List<Detalhe> detail) {

    /** Uma linha da DRE. level 0 = principal, 1 = detalhe; total = linha de soma (= Receita líquida...). */
    public record Linha(String key, String label, BigDecimal value, Integer level, @JsonInclude(JsonInclude.Include.NON_NULL) Boolean total) {
    }

    /** Margem bruta e líquida (%) e ticket médio. */
    public record Indicadores(BigDecimal grossMarginPercent, BigDecimal netMarginPercent, BigDecimal averageTicket) {
    }

    /** Total de uma conta do plano no período. */
    public record Detalhe(String dreGroup, String kind, String name, String code, BigDecimal amount) {
    }
}
