package br.com.farmaciasaoluis.financeiro.taxas;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;

import br.com.farmaciasaoluis.financeiro.taxas.dto.TaxaResponse;

/** Taxas por forma de pagamento (a chave é a forma: dinheiro, pix, debito, credito). */
public interface TaxaRepository extends JpaRepository<TaxaEntity, String> {

    @NativeQuery("""
        SELECT method, fee_percent::numeric AS "feePercent", settlement_days AS "settlementDays"
        FROM payment_method_settings ORDER BY ARRAY_POSITION(ARRAY['dinheiro','pix','debito','credito'], method)""")
    List<TaxaResponse> listar();
}
