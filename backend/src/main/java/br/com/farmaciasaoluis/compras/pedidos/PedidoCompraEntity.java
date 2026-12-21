package br.com.farmaciasaoluis.compras.pedidos;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.Generated;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Pedido de compra ao fornecedor. status: draft (rascunho), sent, partial (recebido em parte), received ou cancelled (tabela purchase_orders). */
@Entity
@Table(name = "purchase_orders")
@Getter
@Setter
public class PedidoCompraEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Generated
    @Column(name = "order_number", nullable = false, insertable = false, updatable = false)
    private Long numero;

    @Column(name = "supplier_id", nullable = false)
    private UUID fornecedorId;

    @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PedidoCompraItemEntity> itens = new ArrayList<>();

    @Column(name = "status", nullable = false)
    private String status = "draft";

    @Column(name = "expected_date")
    private LocalDate previsaoDeEntrega;

    @Column(name = "notes")
    private String observacao;

    @Column(name = "total", nullable = false)
    private BigDecimal total = BigDecimal.ZERO;

    @Column(name = "created_by", nullable = false)
    private UUID criadoPor;

    @Generated
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime atualizadoEm;
}
