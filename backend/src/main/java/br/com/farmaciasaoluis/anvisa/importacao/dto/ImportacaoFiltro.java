package br.com.farmaciasaoluis.anvisa.importacao.dto;

/** Parâmetros da URL da importação: o nome do arquivo e a alíquota de ICMS da lista da CMED (padrão 20, a do Ceará). */
public record ImportacaoFiltro(String fileName, String icmsRate) {
}
