package br.com.farmaciasaoluis.compras.pedidos;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Um produto do pedido de compra (tabela purchase_order_items). */
@Entity
@Table(name = "purchase_order_items")
@Getter
@Setter
public class PedidoCompraItemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "purchase_order_id", nullable = false)
    private PedidoCompraEntity pedido;

    @Column(name = "product_id", nullable = false)
    private UUID produtoId;

    @Column(name = "quantity", nullable = false)
    private Integer quantidade;

    @Column(name = "unit_cost", nullable = false)
    private BigDecimal custoUnitario;

    @Column(name = "received_quantity", nullable = false)
    private Integer quantidadeRecebida = 0;
}
