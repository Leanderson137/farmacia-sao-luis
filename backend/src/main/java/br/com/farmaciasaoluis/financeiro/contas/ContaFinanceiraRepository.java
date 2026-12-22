package br.com.farmaciasaoluis.financeiro.contas;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;

import br.com.farmaciasaoluis.financeiro.contas.dto.ContaFinanceiraResponse;

public interface ContaFinanceiraRepository extends JpaRepository<ContaFinanceiraEntity, UUID> {

    /** Contas com o saldo atual (saldo inicial + entradas − saídas). */
    @NativeQuery("""
        SELECT a.id::text AS id, a.name, a.kind, a.active, a.system_key AS "systemKey",
          a.opening_balance::numeric AS "openingBalance",
          (a.opening_balance + COALESCE(SUM(CASE WHEN t.direction = 'in' THEN t.amount ELSE -t.amount END), 0))::numeric AS balance
        FROM financial_accounts a LEFT JOIN financial_transactions t ON t.account_id = a.id
        GROUP BY a.id ORDER BY a.name""")
    List<ContaFinanceiraResponse> listar();

    /** Conta do sistema: store_cash (caixa da loja) ou main_bank (banco). */
    Optional<ContaFinanceiraEntity> findByChaveDoSistema(String chave);
}
