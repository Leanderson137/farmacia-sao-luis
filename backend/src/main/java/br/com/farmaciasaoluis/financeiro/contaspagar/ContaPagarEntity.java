package br.com.farmaciasaoluis.financeiro.contaspagar;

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

/** Conta a pagar. status: open, partial (paga em parte), paid ou cancelled. estimada = valor ainda não confirmado (gasto fixo variável) (tabela payables). */
@Entity
@Table(name = "payables")
@Getter
@Setter
public class ContaPagarEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "description", nullable = false)
    private String descricao;

    @Column(name = "supplier_id")
    private UUID fornecedorId;

    @Column(name = "chart_account_id", nullable = false)
    private UUID categoriaId;

    @Column(name = "document_number")
    private String numeroDoDocumento;

    @Column(name = "competence_date", nullable = false)
    private LocalDate competencia;

    @Column(name = "due_date", nullable = false)
    private LocalDate vencimento;

    @Column(name = "amount", nullable = false)
    private BigDecimal valor;

    @Column(name = "paid_amount", nullable = false)
    private BigDecimal valorPago = BigDecimal.ZERO;

    @Column(name = "status", nullable = false)
    private String status = "open";

    @Column(name = "installment_number", nullable = false)
    private Short parcela = 1;

    @Column(name = "installment_total", nullable = false)
    private Short totalDeParcelas = 1;

    @Column(name = "goods_receipt_id")
    private UUID notaDeEntradaId;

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

    @Column(name = "recurring_expense_id")
    private UUID gastoFixoId;

    @Column(name = "estimated", nullable = false)
    private Boolean estimada = false;
}
