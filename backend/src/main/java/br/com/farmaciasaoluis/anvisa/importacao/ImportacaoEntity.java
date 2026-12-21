package br.com.farmaciasaoluis.anvisa.importacao;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Última importação de cada tabela de referência: cmed_prices (lista de preços) ou anvisa_registrations (registros) (tabela reference_imports). */
@Entity
@Table(name = "reference_imports")
@Getter
@Setter
public class ImportacaoEntity {

    @Id
    @Column(name = "kind", nullable = false)
    private String tipo;

    @Column(name = "file_name")
    private String arquivo;

    @Column(name = "row_count", nullable = false)
    private Integer linhas;

    @Column(name = "published_at")
    private String publicadaEm;

    @Column(name = "icms_rate")
    private BigDecimal aliquotaDeIcms;

    @Column(name = "imported_at", nullable = false)
    private OffsetDateTime importadaEm;

    @Column(name = "imported_by")
    private UUID importadaPor;
}
