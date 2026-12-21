package br.com.farmaciasaoluis.auditoria;

import java.time.Instant;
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

/** Um registro da trilha de auditoria (tabela audit_log): quem fez o quê, em qual registro, e o antes/depois. */
@Entity
@Table(name = "audit_log")
@Getter
@Setter
public class AuditoriaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private UUID usuarioId;

    /** create, update, delete, price_change, sale_cancel... */
    @Column(name = "action", nullable = false)
    private String acao;

    /** product, sale, payable... */
    @Column(name = "entity", nullable = false)
    private String entidade;

    @Column(name = "entity_id")
    private String entidadeId;

    /** JSON com os dados antes da alteração. */
    @Column(name = "before_data")
    private String antes;

    /** JSON com os dados depois da alteração. */
    @Column(name = "after_data")
    private String depois;

    @Generated
    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant criadoEm;
}
