package br.com.farmaciasaoluis.financeiro.taxas;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Taxa e prazo de recebimento de uma forma de pagamento (dinheiro, pix, debito, credito) (tabela payment_method_settings). */
@Entity
@Table(name = "payment_method_settings")
@Getter
@Setter
public class TaxaEntity {

    @Id
    @Column(name = "method", nullable = false)
    private String formaDePagamento;

    @Column(name = "fee_percent", nullable = false)
    private BigDecimal taxaPercentual = BigDecimal.ZERO;

    @Column(name = "settlement_days", nullable = false)
    private Integer prazoDeRecebimentoDias = 0;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime atualizadaEm;
}
