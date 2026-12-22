package br.com.farmaciasaoluis.estoque;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Aviso publicado a cada entrada de mercadoria (nota de compra, entrada manual, planilha).
 * A área de produtos ouve este aviso para ativar o produto e guardar o último custo.
 */
public record EntradaNoEstoque(UUID produtoId, BigDecimal custoUnitario) {
}
