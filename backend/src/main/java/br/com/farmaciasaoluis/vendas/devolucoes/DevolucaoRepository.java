package br.com.farmaciasaoluis.vendas.devolucoes;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/** Acesso às devoluções e cancelamentos de vendas. */
interface DevolucaoRepository extends JpaRepository<DevolucaoEntity, UUID> {
}
