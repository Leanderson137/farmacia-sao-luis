package br.com.farmaciasaoluis.compras.notas;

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

/** Um produto da nota: o lote em que entrou, o custo da nota e o custo final (com frete e despesas rateados) (tabela goods_receipt_items). */
@Entity
@Table(name = "goods_receipt_items")
@Getter
@Setter
public class NotaEntradaItemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "goods_receipt_id", nullable = false)
    private NotaEntradaEntity nota;

    @Column(name = "product_id", nullable = false)
    private UUID produtoId;

    @Column(name = "lot_id", nullable = false)
    private UUID loteId;

    @Column(name = "quantity", nullable = false)
    private Integer quantidade;

    @Column(name = "invoice_unit_cost", nullable = false)
    private BigDecimal custoNaNota;

    @Column(name = "landed_unit_cost", nullable = false)
    private BigDecimal custoFinal;
}
