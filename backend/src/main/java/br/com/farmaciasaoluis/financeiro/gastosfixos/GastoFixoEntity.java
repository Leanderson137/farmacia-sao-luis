package br.com.farmaciasaoluis.financeiro.gastosfixos;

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

/** Gasto fixo mensal (aluguel, luz, salários...): gera a conta a pagar de cada mês (tabela recurring_expenses). */
@Entity
@Table(name = "recurring_expenses")
@Getter
@Setter
public class GastoFixoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "description", nullable = false)
    private String descricao;

    @Column(name = "chart_account_id", nullable = false)
    private UUID categoriaId;

    @Column(name = "supplier_id")
    private UUID fornecedorId;

    @Column(name = "amount", nullable = false)
    private BigDecimal valor;

    @Column(name = "due_day", nullable = false)
    private Short diaDoVencimento;

    @Column(name = "variable_amount", nullable = false)
    private Boolean valorVariavel = false;

    @Column(name = "starts_on", nullable = false)
    private LocalDate inicio;

    @Column(name = "ends_on")
    private LocalDate fim;

    @Column(name = "active", nullable = false)
    private Boolean ativo = true;

    @Column(name = "notes")
    private String observacao;

    @Column(name = "created_by", nullable = false)
    private UUID criadoPor;

    @Generated
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime atualizadoEm;
}
