package br.com.farmaciasaoluis.vendas.venda;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.Generated;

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

/** Um lote vendido de um produto (o produto pode sair de mais de um lote), com preço, custo e descontos rateados (tabela sale_items). */
@Entity
@Table(name = "sale_items")
@Getter
@Setter
public class VendaItemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_id", nullable = false)
    private VendaEntity venda;

    @Column(name = "product_id", nullable = false)
    private UUID produtoId;

    @Column(name = "lot_id", nullable = false)
    private UUID loteId;

    @Column(name = "quantity", nullable = false)
    private Integer quantidade;

    @Column(name = "returned_quantity", nullable = false)
    private Integer quantidadeDevolvida = 0;

    @Column(name = "unit_price", nullable = false)
    private BigDecimal precoUnitario;

    @Column(name = "unit_cost", nullable = false)
    private BigDecimal custoUnitario;

    @Column(name = "campaign_id")
    private UUID campanhaId;

    @Column(name = "campaign_name")
    private String nomeDaCampanha;

    @Column(name = "campaign_discount_amount", nullable = false)
    private BigDecimal descontoDaCampanha = BigDecimal.ZERO;

    @Column(name = "discount_amount", nullable = false)
    private BigDecimal descontoDoItem = BigDecimal.ZERO;

    @Column(name = "sale_discount_amount", nullable = false)
    private BigDecimal descontoDaVenda = BigDecimal.ZERO;

    @Column(name = "line_total", nullable = false)
    private BigDecimal totalDaLinha;

    @Generated
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadoEm;
}
