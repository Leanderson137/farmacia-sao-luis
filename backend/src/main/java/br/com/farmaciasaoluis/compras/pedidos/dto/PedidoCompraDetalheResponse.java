package br.com.farmaciasaoluis.compras.pedidos.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonUnwrapped;

/** O pedido e os seus produtos. */
public record PedidoCompraDetalheResponse(@JsonUnwrapped PedidoCompraResponse pedido, List<PedidoCompraItemResponse> items) {
}
