package br.com.farmaciasaoluis.configuracoes.empresa;

import java.time.OffsetDateTime;

import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Dados da farmácia (uma única linha, id = 1): cadastro, endereço, responsável técnico e configuração da NFC-e (tabela company_settings). */
@Entity
@Table(name = "company_settings")
@Getter
@Setter
public class EmpresaEntity {

    /** A tabela tem uma única linha. */
    public static final short ID = 1;

    @Id
    @Column(name = "id", nullable = false)
    private Short id = ID;

    @Column(name = "legal_name")
    private String razaoSocial;

    @Column(name = "trade_name")
    private String nomeFantasia = "Farmácia São Luís";

    @Column(name = "cnpj")
    private String cnpj;

    @Column(name = "state_registration")
    private String inscricaoEstadual;

    @Column(name = "municipal_registration")
    private String inscricaoMunicipal;

    @Column(name = "address_street")
    private String logradouro;

    @Column(name = "address_number")
    private String numero;

    @Column(name = "address_district")
    private String bairro;

    @Column(name = "city")
    private String cidade = "Horizonte";

    @Column(name = "city_ibge_code")
    private String codigoIbgeDaCidade;

    @Column(name = "uf")
    private String uf = "CE";

    @Column(name = "zip_code")
    private String cep;

    @Column(name = "phone")
    private String telefone;

    @Column(name = "tax_regime")
    private String regimeTributario;

    @Column(name = "afe_number")
    private String afe;

    @Column(name = "technical_responsible_name")
    private String responsavelTecnico;

    @Column(name = "technical_responsible_crf")
    private String crfDoResponsavel;

    @Column(name = "nfce_environment", nullable = false)
    private String ambienteDaNfce = "homologacao";

    @Column(name = "nfce_series", nullable = false)
    private Integer serieDaNfce = 1;

    @Column(name = "nfce_next_number", nullable = false)
    private Integer proximoNumeroDaNfce = 1;

    @Column(name = "nfce_csc_id")
    private String idDoCsc;

    @Column(name = "fiscal_provider", nullable = false)
    private String emissorFiscal = "nao_configurado";

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime atualizadoEm;
}
