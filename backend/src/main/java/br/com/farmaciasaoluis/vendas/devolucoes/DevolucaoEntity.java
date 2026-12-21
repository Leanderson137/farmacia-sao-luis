package br.com.farmaciasaoluis.vendas.devolucoes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.Generated;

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

/** Cancelamento (venda inteira) ou devolução (alguns itens) de uma venda, com o reembolso (tabela sale_returns). */
@Entity
@Table(name = "sale_returns")
@Getter
@Setter
public class DevolucaoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Generated
    @Column(name = "return_number", nullable = false, insertable = false, updatable = false)
    private Long numero;

    @Column(name = "sale_id", nullable = false)
    private UUID vendaId;

    @Column(name = "kind", nullable = false)
    private String tipo;

    @Column(name = "reason", nullable = false)
    private String motivo;

    @Column(name = "refund_method", nullable = false)
    private String formaDeReembolso;

    @OneToMany(mappedBy = "devolucao", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DevolucaoItemEntity> itens = new ArrayList<>();

    @Column(name = "refund_amount", nullable = false)
    private BigDecimal valorReembolsado = BigDecimal.ZERO;

    @Column(name = "cost_amount", nullable = false)
    private BigDecimal custoDevolvido = BigDecimal.ZERO;

    @Column(name = "created_by", nullable = false)
    private UUID criadaPor;

    @Generated
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadaEm;
}
