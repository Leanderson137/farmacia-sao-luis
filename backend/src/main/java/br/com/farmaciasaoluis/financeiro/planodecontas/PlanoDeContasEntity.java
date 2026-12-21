package br.com.farmaciasaoluis.financeiro.planodecontas;

import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Categoria do plano de contas (receita ou despesa), ligada a uma linha da DRE (tabela chart_of_accounts). */
@Entity
@Table(name = "chart_of_accounts")
@Getter
@Setter
public class PlanoDeContasEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id")
    private UUID id;

    @Column(name = "code", nullable = false)
    private String codigo;

    @Column(name = "name", nullable = false)
    private String nome;

    @Column(name = "kind", nullable = false)
    private String tipo;

    @Column(name = "dre_group", nullable = false)
    private String linhaDaDre;

    @Column(name = "system_key")
    private String chaveDoSistema;

    @Column(name = "active", nullable = false)
    private Boolean ativa = true;
}
