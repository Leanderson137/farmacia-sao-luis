package br.com.farmaciasaoluis.vendas.venda;

import java.math.BigDecimal;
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
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Venda no caixa. status: completed, partially_returned, returned ou cancelled (tabela sales). */
@Entity
@Table(name = "sales")
@Getter
@Setter
public class VendaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Generated
    @Column(name = "sale_number", nullable = false, insertable = false, updatable = false)
    private Long numero;

    @Column(name = "customer_id")
    private UUID clienteId;

    @Column(name = "customer_name")
    private String nomeDoCliente;

    @Column(name = "customer_cpf")
    private String cpfDoCliente;

    @Column(name = "subtotal", nullable = false)
    private BigDecimal subtotal;

    @Column(name = "campaign_discount_total", nullable = false)
    private BigDecimal descontoDeCampanhas = BigDecimal.ZERO;

    @Column(name = "item_discount_total", nullable = false)
    private BigDecimal descontoNosItens = BigDecimal.ZERO;

    @Column(name = "sale_discount_total", nullable = false)
    private BigDecimal descontoNaVenda = BigDecimal.ZERO;

    @Column(name = "discount_total", nullable = false)
    private BigDecimal descontoTotal = BigDecimal.ZERO;

    @Column(name = "total", nullable = false)
    private BigDecimal total;

    @Column(name = "cost_total", nullable = false)
    private BigDecimal custoTotal = BigDecimal.ZERO;

    @OneToMany(mappedBy = "venda", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("criadoEm, id")
    private List<VendaItemEntity> itens = new ArrayList<>();

    @OneToMany(mappedBy = "venda", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<VendaPagamentoEntity> pagamentos = new ArrayList<>();

    @Column(name = "status", nullable = false)
    private String status = "completed";

    @Column(name = "sold_by", nullable = false)
    private UUID vendidaPor;

    @Column(name = "discount_approved_by")
    private UUID descontoAprovadoPor;

    @Column(name = "discount_approved_at")
    private OffsetDateTime descontoAprovadoEm;

    @Column(name = "cancelled_by")
    private UUID canceladaPor;

    @Column(name = "cancelled_at")
    private OffsetDateTime canceladaEm;

    @Column(name = "cancel_reason")
    private String motivoDoCancelamento;

    @Generated
    @Column(name = "sold_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime vendidaEm;

    @Generated
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadaEm;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime atualizadaEm;
}
