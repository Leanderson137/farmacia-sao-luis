package br.com.farmaciasaoluis.financeiro.gastosfixos.dto;

import java.math.BigDecimal;
import java.util.List;

/** A lista de gastos fixos e o resumo do mês. */
public record GastosFixosResponse(List<GastoFixoResponse> items, Resumo summary) {

    /** Total mensal dos ativos, quantos estão ativos, quantos já foram pagos no mês e quanto falta pagar. */
    public record Resumo(BigDecimal monthlyTotal, Integer activeCount, Integer paidThisMonth, BigDecimal openThisMonth) {
    }
}
