package br.com.farmaciasaoluis.financeiro.contaspagar.dto;

import java.util.List;

/** As contas criadas (uma por parcela). */
public record ContasCriadasResponse(List<String> ids) {
}
