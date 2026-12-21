package br.com.farmaciasaoluis.financeiro.dre.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;

/** DRE gerencial do período: as linhas (receita, custos, despesas, resultado), os indicadores e o detalhe por conta. */
public record DreResponse(String start, String end, Integer salesCount, List<Linha> lines, Indicadores indicators, List<Detalhe> detail) {

    /** Uma linha da DRE. level 0 = principal, 1 = detalhe; total = linha de soma (= Receita líquida...). */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Linha(String key, String label, Double value, Integer level, Boolean total) {
    }

    /** Margem bruta e líquida (%) e ticket médio. */
    public record Indicadores(Double grossMarginPercent, Double netMarginPercent, Double averageTicket) {
    }

    /** Total de uma conta do plano no período. */
    public record Detalhe(String dreGroup, String kind, String name, String code, Double amount) {
    }
}
