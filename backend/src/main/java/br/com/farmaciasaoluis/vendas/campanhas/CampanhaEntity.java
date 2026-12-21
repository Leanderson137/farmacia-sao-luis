package br.com.farmaciasaoluis.vendas.campanhas;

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

/** Campanha de desconto (%) para um produto ou uma categoria, válida num período (tabela sales_campaigns). */
@Entity
@Table(name = "sales_campaigns")
@Getter
@Setter
public class CampanhaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "name", nullable = false)
    private String nome;

    @Column(name = "discount_percent", nullable = false)
    private BigDecimal descontoPercentual;

    @Column(name = "product_id")
    private UUID produtoId;

    @Column(name = "category_id")
    private UUID categoriaId;

    @Column(name = "starts_at", nullable = false)
    private OffsetDateTime inicio;

    @Column(name = "ends_at", nullable = false)
    private OffsetDateTime fim;

    @Column(name = "active", nullable = false)
    private Boolean ativa = true;

    @Column(name = "created_by", nullable = false)
    private UUID criadaPor;

    @Generated
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadaEm;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime atualizadaEm;
}
