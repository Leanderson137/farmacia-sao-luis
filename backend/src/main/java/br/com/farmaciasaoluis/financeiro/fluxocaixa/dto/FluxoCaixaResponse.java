package br.com.farmaciasaoluis.financeiro.fluxocaixa.dto;

import java.math.BigDecimal;
import java.util.List;

/** Fluxo de caixa diário: saldo inicial, contas já vencidas antes do período e cada dia com o saldo projetado. */
public record FluxoCaixaResponse(String start, String end, BigDecimal openingBalance, Atrasadas overdue, List<Dia> days) {

    /** Total a receber e a pagar já vencido antes do período. */
    public record Atrasadas(BigDecimal receivables, BigDecimal payables) {
    }

    /** Um dia: realizado, previsto e o saldo projetado no fim do dia. */
    public record Dia(String day, BigDecimal realizedIn, BigDecimal realizedOut, BigDecimal expectedIn, BigDecimal expectedOut, BigDecimal projectedBalance) {
    }
}
