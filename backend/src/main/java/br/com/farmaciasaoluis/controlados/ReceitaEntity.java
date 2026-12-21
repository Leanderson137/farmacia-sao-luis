package br.com.farmaciasaoluis.controlados;

import java.time.LocalDate;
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

/** Receita retida na venda de medicamento controlado (dados do prescritor, do paciente e do comprador) (tabela prescriptions). */
@Entity
@Table(name = "prescriptions")
@Getter
@Setter
public class ReceitaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "sale_id", nullable = false)
    private UUID vendaId;

    @Column(name = "prescription_type", nullable = false)
    private String tipo;

    @Column(name = "prescription_number")
    private String numero;

    @Column(name = "issue_date", nullable = false)
    private LocalDate emissao;

    @Column(name = "prescriber_name", nullable = false)
    private String prescritor;

    @Column(name = "prescriber_council", nullable = false)
    private String conselho;

    @Column(name = "prescriber_council_number", nullable = false)
    private String numeroNoConselho;

    @Column(name = "prescriber_uf", nullable = false)
    private String ufDoConselho;

    @Column(name = "patient_name", nullable = false)
    private String paciente;

    @Column(name = "patient_document")
    private String documentoDoPaciente;

    @Column(name = "patient_age")
    private Integer idadeDoPaciente;

    @Column(name = "patient_sex")
    private String sexoDoPaciente;

    @Column(name = "buyer_name", nullable = false)
    private String comprador;

    @Column(name = "buyer_document_type", nullable = false)
    private String tipoDeDocumentoDoComprador;

    @Column(name = "buyer_document", nullable = false)
    private String documentoDoComprador;

    @Column(name = "buyer_document_issuer")
    private String orgaoEmissor;

    @Column(name = "buyer_address")
    private String enderecoDoComprador;

    @Column(name = "buyer_phone")
    private String telefoneDoComprador;

    @Column(name = "retained", nullable = false)
    private Boolean retida = true;

    @Column(name = "notes")
    private String observacao;

    @Column(name = "registered_by", nullable = false)
    private UUID registradaPor;

    @Generated
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadaEm;
}
