package br.com.farmaciasaoluis.configuracoes.fiscal;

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

/** NFC-e de uma venda. status: pending (na fila), processing, authorized, rejected, contingency, cancelled ou not_required (tabela fiscal_documents). */
@Entity
@Table(name = "fiscal_documents")
@Getter
@Setter
public class NotaFiscalEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "sale_id", nullable = false)
    private UUID vendaId;

    @Column(name = "model", nullable = false)
    private Short modelo = 65;

    @Column(name = "series")
    private Integer serie;

    @Column(name = "number")
    private Integer numero;

    @Column(name = "access_key")
    private String chaveDeAcesso;

    @Column(name = "status", nullable = false)
    private String status = "pending";

    @Column(name = "protocol")
    private String protocolo;

    @Column(name = "status_message")
    private String mensagem;

    @Column(name = "attempts", nullable = false)
    private Integer tentativas = 0;

    @Column(name = "issued_at")
    private OffsetDateTime emitidaEm;

    @Column(name = "cancelled_at")
    private OffsetDateTime canceladaEm;

    @Generated
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadaEm;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime atualizadaEm;
}
