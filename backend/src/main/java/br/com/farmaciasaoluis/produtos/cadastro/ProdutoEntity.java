package br.com.farmaciasaoluis.produtos.cadastro;

import java.math.BigDecimal;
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

/**
 * Produto cadastrado (tabela products): dados do cadastro, preço e regras de receita.
 * O saldo e a validade não ficam aqui: vêm dos lotes (área de estoque) e são calculados nas consultas do ProdutoRepository.
 * A categoria fica só pelo id, para esta classe não depender de outra área.
 */
@Entity
@Table(name = "products")
@Getter
@Setter
public class ProdutoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "name", nullable = false)
    private String nome;

    @Column(name = "active_ingredient")
    private String principioAtivo;

    @Column(name = "concentration")
    private String concentracao;

    @Column(name = "presentation")
    private String apresentacao;

    @Column(name = "manufacturer")
    private String fabricante;

    @Column(name = "sku", nullable = false, unique = true)
    private String codigoInterno;

    @Column(name = "barcode")
    private String codigoDeBarras;

    @Column(name = "category_id", nullable = false)
    private UUID categoriaId;

    @Column(name = "unit_of_measure", nullable = false)
    private String unidade = "UN";

    /** Último custo de compra: só referência para o preço. O lucro usa o custo de cada lote. */
    @Column(name = "last_cost", nullable = false)
    private BigDecimal ultimoCusto = BigDecimal.ZERO;

    @Column(name = "sale_price", nullable = false)
    private BigDecimal precoVenda = BigDecimal.ZERO;

    /** Preço máximo ao consumidor (tabela da CMED). */
    @Column(name = "pmc")
    private BigDecimal pmc;

    @Column(name = "minimum_stock", nullable = false)
    private Integer estoqueMinimo = 0;

    @Column(name = "alert_days_before_expiry", nullable = false)
    private Integer diasDeAlertaDeValidade = 15;

    @Column(name = "anvisa_registration")
    private String registroAnvisa;

    /** referencia, generico, similar ou nao_medicamento. */
    @Column(name = "drug_type")
    private String tipoDeMedicamento;

    /** sem_tarja, vermelha ou preta. */
    @Column(name = "tarja")
    private String tarja;

    /** Lista da Portaria 344 (A1...C5) ou ANTIMICROBIANO. Preenchida = medicamento controlado. */
    @Column(name = "control_list")
    private String listaDeControle;

    @Column(name = "requires_prescription", nullable = false)
    private Boolean exigeReceita = false;

    @Column(name = "retains_prescription", nullable = false)
    private Boolean retemReceita = false;

    @Column(name = "ncm")
    private String ncm;

    @Column(name = "cest")
    private String cest;

    @Column(name = "tax_origin")
    private Short origemFiscal;

    @Column(name = "active", nullable = false)
    private Boolean ativo = true;

    /** Código GGREM da tabela da CMED, quando o produto veio de lá. */
    @Column(name = "catalog_ggrem")
    private String ggremDaTabela;

    /** Preço sugerido pela tabela da CMED, quando o produto veio de lá. */
    @Column(name = "catalog_sale_price")
    private BigDecimal precoDaTabela;

    @Column(name = "created_by", nullable = false, updatable = false)
    private UUID criadoPor;

    @Generated
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime atualizadoEm;
}
