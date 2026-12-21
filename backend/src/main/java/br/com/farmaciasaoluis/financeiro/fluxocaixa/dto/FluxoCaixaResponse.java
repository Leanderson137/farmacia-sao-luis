package br.com.farmaciasaoluis.financeiro.fluxocaixa.dto;

import java.util.List;

/** Fluxo de caixa diário: saldo inicial, contas já vencidas antes do período e cada dia com o saldo projetado. */
public record FluxoCaixaResponse(String start, String end, Double openingBalance, Atrasadas overdue, List<Dia> days) {

    /** Total a receber e a pagar já vencido antes do período. */
    public record Atrasadas(Double receivables, Double payables) {
    }

    /** Um dia: realizado, previsto e o saldo projetado no fim do dia. */
    public record Dia(String day, Double realizedIn, Double realizedOut, Double expectedIn, Double expectedOut, Double projectedBalance) {
    }
}
