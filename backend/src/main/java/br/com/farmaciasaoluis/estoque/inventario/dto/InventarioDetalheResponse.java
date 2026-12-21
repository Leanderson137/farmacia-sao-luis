package br.com.farmaciasaoluis.estoque.inventario.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** O inventário e os seus lotes. */
public record InventarioDetalheResponse(@JsonUnwrapped InventarioResponse inventario, List<InventarioItemResponse> items) {
}
