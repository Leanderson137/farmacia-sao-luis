package br.com.farmaciasaoluis.financeiro.planodecontas.dto;

import org.jspecify.annotations.Nullable;

/** Categoria do plano de contas. kind: revenue ou expense; dreGroup: a linha da DRE. */
public record PlanoDeContasResponse(String id, String code, String name, String kind, String dreGroup, @Nullable String systemKey, Boolean active) {
}
