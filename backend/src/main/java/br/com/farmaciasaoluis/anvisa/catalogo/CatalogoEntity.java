package br.com.farmaciasaoluis.anvisa.catalogo;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Uma apresentação da lista de preços da CMED (ANVISA): códigos, preço fábrica (PF) e preço máximo ao consumidor (PMC) (tabela medicine_catalog). */
@Entity
@Table(name = "medicine_catalog")
@Getter
@Setter
public class CatalogoEntity {

    @Id
    @Column(name = "ggrem", nullable = false)
    private String ggrem;

    @Column(name = "ean1")
    private String ean1;

    @Column(name = "ean2")
    private String ean2;

    @Column(name = "ean3")
    private String ean3;

    @Column(name = "registration")
    private String registro;

    @Column(name = "product_registration")
    private String registroDoProduto;

    @Column(name = "product_name", nullable = false)
    private String produto;

    @Column(name = "presentation")
    private String apresentacao;

    @Column(name = "substance")
    private String substancia;

    @Column(name = "laboratory")
    private String laboratorio;

    @Column(name = "laboratory_cnpj")
    private String cnpjDoLaboratorio;

    @Column(name = "therapeutic_class")
    private String classeTerapeutica;

    @Column(name = "product_type")
    private String tipoDeProduto;

    @Column(name = "price_regime")
    private String regimeDePreco;

    @Column(name = "pf_without_tax")
    private BigDecimal pfSemImpostos;

    @Column(name = "pf")
    private BigDecimal pf;

    @Column(name = "pmc")
    private BigDecimal pmc;

    @Column(name = "icms_rate", nullable = false)
    private BigDecimal aliquotaDeIcms;

    @Column(name = "icms_exempt", nullable = false)
    private Boolean isentoDeIcms = false;

    @Column(name = "hospital_only", nullable = false)
    private Boolean usoHospitalar = false;

    @Column(name = "tarja")
    private String tarja;

    @Column(name = "marketed_last_year")
    private Boolean comercializadoNoUltimoAno;
}
