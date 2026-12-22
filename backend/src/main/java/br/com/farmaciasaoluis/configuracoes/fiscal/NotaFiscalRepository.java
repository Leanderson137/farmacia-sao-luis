package br.com.farmaciasaoluis.configuracoes.fiscal;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;

import br.com.farmaciasaoluis.configuracoes.fiscal.dto.NotaFiscalResponse;
import br.com.farmaciasaoluis.configuracoes.fiscal.dto.NotasFiscaisResponse;

public interface NotaFiscalRepository extends JpaRepository<NotaFiscalEntity, UUID> {

    @NativeQuery("""
        SELECT f.id::text AS id, f.status, f.model::int AS model, f.series, f.number, f.access_key AS "accessKey", f.protocol,
          f.status_message AS "statusMessage", f.attempts, f.issued_at AS "issuedAt", f.created_at AS "createdAt",
          s.sale_number::text AS "saleNumber", s.total::numeric AS total, s.sold_at AS "soldAt", s.status AS "saleStatus"
        FROM fiscal_documents f JOIN sales s ON s.id = f.sale_id
        WHERE (CAST(:status AS text) IS NULL OR f.status = CAST(:status AS text))
          AND (CAST(:inicio AS text) IS NULL OR (s.sold_at AT TIME ZONE 'America/Fortaleza')::date >= CAST(:inicio AS date))
          AND (CAST(:fim AS text) IS NULL OR (s.sold_at AT TIME ZONE 'America/Fortaleza')::date <= CAST(:fim AS date))
        ORDER BY s.sold_at DESC LIMIT 1000""")
    List<NotaFiscalResponse> listar(String status, String inicio, String fim);

    @NativeQuery("SELECT status, COUNT(*)::int AS count FROM fiscal_documents GROUP BY status")
    List<NotasFiscaisResponse.Total> totaisPorStatus();

    @NativeQuery("SELECT fiscal_provider FROM company_settings WHERE id = 1")
    String emissor();

    List<NotaFiscalEntity> findByVendaId(UUID vendaId);
}
