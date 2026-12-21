package br.com.farmaciasaoluis.compras.pedidos.dto;

import br.com.farmaciasaoluis.comum.validacao.Formatos;
import br.com.farmaciasaoluis.comum.validacao.UmDe;
import jakarta.validation.constraints.Pattern;

/** Filtros da lista de pedidos (parâmetros da URL). */
public record PedidoCompraFiltro(
    @UmDe(value = {"draft", "sent", "partial", "received", "cancelled"}, message = "O status é inválido.")
    String status,

    @Pattern(regexp = Formatos.UUID, message = "O fornecedor é inválido.")
    String supplierId) {
}
