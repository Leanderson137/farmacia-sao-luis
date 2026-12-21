package br.com.farmaciasaoluis.vendas.venda;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import org.hibernate.annotations.Generated;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Pagamento da venda: forma (dinheiro, pix, debito, credito), valor, troco e dados do cartão (tabela sale_payments). */
@Entity
@Table(name = "sale_payments")
@Getter
@Setter
public class VendaPagamentoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_id", nullable = false)
    private VendaEntity venda;

    @Column(name = "method", nullable = false)
    private String forma;

    @Column(name = "amount", nullable = false)
    private BigDecimal valor;

    @Column(name = "amount_received", nullable = false)
    private BigDecimal valorRecebido;

    @Column(name = "change_given", nullable = false)
    private BigDecimal troco = BigDecimal.ZERO;

    @Column(name = "installments", nullable = false)
    private Short parcelas = 1;

    @Column(name = "card_brand")
    private String bandeira;

    @Column(name = "authorization_code")
    private String codigoDeAutorizacao;

    @Column(name = "nsu")
    private String nsu;

    @Generated
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadoEm;
}
