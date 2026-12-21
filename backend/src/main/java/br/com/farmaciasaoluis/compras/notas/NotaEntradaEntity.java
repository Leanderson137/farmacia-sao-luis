package br.com.farmaciasaoluis.compras.notas;

import java.math.BigDecimal;
import java.time.LocalDate;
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

/** Nota de entrada (recebimento de mercadoria). status: posted (lançada) ou cancelled (estornada) (tabela goods_receipts). */
@Entity
@Table(name = "goods_receipts")
@Getter
@Setter
public class NotaEntradaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Generated
    @Column(name = "receipt_number", nullable = false, insertable = false, updatable = false)
    private Long numero;

    @Column(name = "supplier_id", nullable = false)
    private UUID fornecedorId;

    @Column(name = "purchase_order_id")
    private UUID pedidoId;

    @Column(name = "invoice_number", nullable = false)
    private String numeroDaNota;

    @Column(name = "invoice_series")
    private String serie;

    @Column(name = "invoice_key")
    private String chaveDeAcesso;

    @Column(name = "issue_date", nullable = false)
    private LocalDate emissao;

    @Column(name = "products_total", nullable = false)
    private BigDecimal totalDosProdutos;

    @Column(name = "freight", nullable = false)
    private BigDecimal frete = BigDecimal.ZERO;

    @Column(name = "other_costs", nullable = false)
    private BigDecimal outrasDespesas = BigDecimal.ZERO;

    @Column(name = "discount", nullable = false)
    private BigDecimal desconto = BigDecimal.ZERO;

    @Column(name = "total", nullable = false)
    private BigDecimal total;

    @OneToMany(mappedBy = "nota", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<NotaEntradaItemEntity> itens = new ArrayList<>();

    @Column(name = "status", nullable = false)
    private String status = "posted";

    @Column(name = "notes")
    private String observacao;

    @Column(name = "created_by", nullable = false)
    private UUID criadoPor;

    @Generated
    @Column(name = "received_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime recebidaEm;

    @Generated
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadoEm;
}
