package br.com.farmaciasaoluis.estoque.inventario.dto;

/** Encerramento do inventário. zeroUncounted = true zera o saldo dos lotes que não foram contados. */
public record EncerramentoRequest(Boolean zeroUncounted) {
}
