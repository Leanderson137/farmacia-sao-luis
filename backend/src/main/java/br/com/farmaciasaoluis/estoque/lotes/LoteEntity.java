package br.com.farmaciasaoluis.estoque.lotes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.Generated;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Lote de um produto: número, validade, saldo e custo. status: active, expiring_soon, expired ou discarded (tabela lots). */
@Entity
@Table(name = "lots")
@Getter
@Setter
public class LoteEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "product_id", nullable = false)
    private UUID produtoId;

    @Column(name = "lot_number", nullable = false)
    private String numero;

    @Column(name = "manufacture_date")
    private LocalDate fabricacao;

    @Column(name = "expiration_date", nullable = false)
    private LocalDate validade;

    @Column(name = "quantity", nullable = false)
    private Integer quantidade = 0;

    @Column(name = "unit_cost", nullable = false)
    private BigDecimal custoUnitario;

    @Column(name = "status", nullable = false)
    private String status = "active";

    @Generated
    @Column(name = "received_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime recebidoEm;

    @Generated
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime atualizadoEm;

    @Column(name = "supplier_id")
    private UUID fornecedorId;

    @Column(name = "goods_receipt_id")
    private UUID notaDeEntradaId;
}
