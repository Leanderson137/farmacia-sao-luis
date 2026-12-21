package br.com.farmaciasaoluis.vendas.devolucoes;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Um item devolvido: quantidade, valor reembolsado e se voltou ao estoque (tabela sale_return_items). */
@Entity
@Table(name = "sale_return_items")
@Getter
@Setter
public class DevolucaoItemEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_return_id", nullable = false)
    private DevolucaoEntity devolucao;

    @Column(name = "sale_item_id", nullable = false)
    private UUID itemDaVendaId;

    @Column(name = "quantity", nullable = false)
    private Integer quantidade;

    @Column(name = "amount", nullable = false)
    private BigDecimal valor;

    @Column(name = "restock", nullable = false)
    private Boolean voltouAoEstoque;
}
