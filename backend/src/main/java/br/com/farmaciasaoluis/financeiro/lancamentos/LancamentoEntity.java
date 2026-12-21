package br.com.farmaciasaoluis.financeiro.lancamentos;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.DynamicInsert;
import org.hibernate.annotations.Generated;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/**
 * Lançamento já realizado numa conta financeira (entrada in ou saída out) (tabela financial_transactions).
 * Sem data (ocorridoEm vazio), o banco grava o momento atual.
 */
@Entity
@DynamicInsert
@Table(name = "financial_transactions")
@Getter
@Setter
public class LancamentoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "account_id", nullable = false)
    private UUID contaId;

    @Column(name = "direction", nullable = false)
    private String direcao;

    @Column(name = "amount", nullable = false)
    private BigDecimal valor;

    @Column(name = "occurred_at", nullable = false)
    private OffsetDateTime ocorridoEm;

    @Column(name = "chart_account_id", nullable = false)
    private UUID categoriaId;

    @Column(name = "description", nullable = false)
    private String descricao;

    @Column(name = "payable_id")
    private UUID contaPagarId;

    @Column(name = "receivable_id")
    private UUID contaReceberId;

    @Column(name = "sale_id")
    private UUID vendaId;

    @Column(name = "sale_return_id")
    private UUID devolucaoId;

    @Column(name = "transfer_group")
    private UUID grupoDeTransferencia;

    @Column(name = "created_by", nullable = false)
    private UUID criadoPor;

    @Generated
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadoEm;
}
