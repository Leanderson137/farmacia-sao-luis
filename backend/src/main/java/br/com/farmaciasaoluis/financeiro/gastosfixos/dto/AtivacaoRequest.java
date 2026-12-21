package br.com.farmaciasaoluis.financeiro.gastosfixos.dto;

/** Pausar (active = false) ou retomar (active = true) um gasto fixo. */
public record AtivacaoRequest(Boolean active) {
}
