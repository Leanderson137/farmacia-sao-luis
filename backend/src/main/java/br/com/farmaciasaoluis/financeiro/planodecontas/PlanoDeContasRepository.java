package br.com.farmaciasaoluis.financeiro.planodecontas;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;

import br.com.farmaciasaoluis.financeiro.planodecontas.dto.PlanoDeContasResponse;

public interface PlanoDeContasRepository extends JpaRepository<PlanoDeContasEntity, UUID> {

    @NativeQuery("""
        SELECT id::text AS id, code, name, kind, dre_group AS "dreGroup", system_key AS "systemKey", active
        FROM chart_of_accounts ORDER BY code""")
    List<PlanoDeContasResponse> listar();

    /** Categoria do sistema: sales_revenue, purchases, transfer, sale_refund... */
    Optional<PlanoDeContasEntity> findByChaveDoSistema(String chave);
}
