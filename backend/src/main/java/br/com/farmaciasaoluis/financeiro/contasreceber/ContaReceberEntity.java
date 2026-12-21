package br.com.farmaciasaoluis.financeiro.contasreceber;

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

/** Conta a receber (venda no Pix ou cartão, ou lançada à mão). valor = bruto − taxa. status: open, partial, received ou cancelled (tabela receivables). */
@Entity
@Table(name = "receivables")
@Getter
@Setter
public class ContaReceberEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "description", nullable = false)
    private String descricao;

    @Column(name = "customer_id")
    private UUID clienteId;

    @Column(name = "chart_account_id", nullable = false)
    private UUID categoriaId;

    @Column(name = "method")
    private String forma;

    @Column(name = "competence_date", nullable = false)
    private LocalDate competencia;

    @Column(name = "due_date", nullable = false)
    private LocalDate vencimento;

    @Column(name = "gross_amount", nullable = false)
    private BigDecimal valorBruto;

    @Column(name = "fee_amount", nullable = false)
    private BigDecimal taxa = BigDecimal.ZERO;

    @Column(name = "amount", nullable = false)
    private BigDecimal valor;

    @Column(name = "received_amount", nullable = false)
    private BigDecimal valorRecebido = BigDecimal.ZERO;

    @Column(name = "status", nullable = false)
    private String status = "open";

    @Column(name = "sale_id")
    private UUID vendaId;

    @Column(name = "sale_payment_id")
    private UUID pagamentoDaVendaId;

    @Column(name = "notes")
    private String observacao;

    @Column(name = "created_by", nullable = false)
    private UUID criadaPor;

    @Generated
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadaEm;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime atualizadaEm;
}
