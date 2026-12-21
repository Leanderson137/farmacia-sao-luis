package br.com.farmaciasaoluis.financeiro.contas;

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

/** Conta financeira: caixa da loja (cash), banco (bank) ou maquininha (acquirer) (tabela financial_accounts). */
@Entity
@Table(name = "financial_accounts")
@Getter
@Setter
public class ContaFinanceiraEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "name", nullable = false)
    private String nome;

    @Column(name = "kind", nullable = false)
    private String tipo;

    @Column(name = "opening_balance", nullable = false)
    private BigDecimal saldoInicial = BigDecimal.ZERO;

    @Column(name = "active", nullable = false)
    private Boolean ativa = true;

    @Column(name = "system_key")
    private String chaveDoSistema;

    @Generated
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadaEm;
}
