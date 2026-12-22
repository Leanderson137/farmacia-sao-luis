package br.com.farmaciasaoluis.relatorios.dto;

import java.math.BigDecimal;
import java.util.List;

/** Vendas por dia (com custo e lucro bruto) e por forma de pagamento. */
public record VendasPorDiaResponse(String start, String end, List<Dia> days, List<Forma> byMethod) {

    public record Dia(String day, Integer count, BigDecimal total, BigDecimal cost, BigDecimal grossProfit, BigDecimal discounts) {
    }

    public record Forma(String method, Integer count, BigDecimal amount) {
    }
}
