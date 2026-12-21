package br.com.farmaciasaoluis.estoque.validade;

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

/** Alerta de validade de um lote. nivel: attention ou critical (tabela alerts). */
@Entity
@Table(name = "alerts")
@Getter
@Setter
public class AlertaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "lot_id", nullable = false)
    private UUID loteId;

    @Column(name = "level", nullable = false)
    private String nivel;

    @Column(name = "seen", nullable = false)
    private Boolean visto = false;

    @Generated
    @Column(name = "triggered_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime disparadoEm;

    @Generated
    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private OffsetDateTime criadoEm;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime atualizadoEm;
}
