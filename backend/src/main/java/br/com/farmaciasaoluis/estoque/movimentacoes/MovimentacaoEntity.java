package br.com.farmaciasaoluis.estoque.movimentacoes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.Generated;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Movimentação de estoque: entrada, venda, perda, ajuste... (quantidade positiva entra, negativa sai) (tabela movements). */
@Entity
@Table(name = "movements")
@Getter
@Setter
public class MovimentacaoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "lot_id", nullable = false)
    private UUID loteId;

    @Column(name = "user_id", nullable = false)
    private UUID usuarioId;

    @Column(name = "type", nullable = false)
    private String tipo;

    @Column(name = "quantity_delta", nullable = false)
    private Integer quantidade;

    @Column(name = "balance_after", nullable = false)
    private Integer saldoDepois;

    @Column(name = "unit_cost", nullable = false)
    private BigDecimal custoUnitario;

    @Column(name = "loss_reason")
    private String motivoDaPerda;

    @Column(name = "reason")
    private String observacao;

    @Column(name = "ref_type")
    private String origemTipo;

    @Column(name = "ref_id")
    private UUID origemId;

    @Generated
    @Column(name = "moved_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime movimentadoEm;

    @Generated
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadoEm;
}
