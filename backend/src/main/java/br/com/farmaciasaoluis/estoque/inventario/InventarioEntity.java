package br.com.farmaciasaoluis.estoque.inventario;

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

/** Inventário (contagem do estoque). status: open, closed ou cancelled (tabela inventory_counts). */
@Entity
@Table(name = "inventory_counts")
@Getter
@Setter
public class InventarioEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Generated
    @Column(name = "count_number", nullable = false, insertable = false, updatable = false)
    private Long numero;

    @Column(name = "description", nullable = false)
    private String descricao;

    @Column(name = "category_id")
    private UUID categoriaId;

    @Column(name = "status", nullable = false)
    private String status = "open";

    @Column(name = "started_by", nullable = false)
    private UUID abertoPor;

    @Column(name = "closed_by")
    private UUID encerradoPor;

    @Generated
    @Column(name = "started_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime abertoEm;

    @Column(name = "closed_at")
    private OffsetDateTime encerradoEm;
}
