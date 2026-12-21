package br.com.farmaciasaoluis.compras.fornecedores;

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

/** Fornecedor (distribuidora ou laboratório), com os prazos de entrega e de pagamento (tabela suppliers). */
@Entity
@Table(name = "suppliers")
@Getter
@Setter
public class FornecedorEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "cnpj", nullable = false)
    private String cnpj;

    @Column(name = "legal_name", nullable = false)
    private String razaoSocial;

    @Column(name = "trade_name")
    private String nomeFantasia;

    @Column(name = "state_registration")
    private String inscricaoEstadual;

    @Column(name = "phone")
    private String telefone;

    @Column(name = "email")
    private String email;

    @Column(name = "contact_name")
    private String contato;

    @Column(name = "lead_time_days", nullable = false)
    private Integer prazoDeEntregaDias = 3;

    @Column(name = "payment_terms_days", nullable = false)
    private Integer prazoDePagamentoDias = 30;

    @Column(name = "notes")
    private String observacao;

    @Column(name = "active", nullable = false)
    private Boolean ativo = true;

    @Generated
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime atualizadoEm;
}
