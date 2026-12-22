package br.com.farmaciasaoluis.compras.fornecedores;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;

import br.com.farmaciasaoluis.compras.fornecedores.dto.FornecedorResponse;

interface FornecedorRepository extends JpaRepository<FornecedorEntity, UUID> {

    /** Fornecedor com o total a pagar em aberto e a data da última compra. */
    String FORNECEDOR = """
        SELECT s.id::text AS id, s.cnpj, s.legal_name AS "legalName", s.trade_name AS "tradeName",
          s.state_registration AS "stateRegistration", s.phone, s.email, s.contact_name AS "contactName",
          s.lead_time_days AS "leadTimeDays", s.payment_terms_days AS "paymentTermsDays", s.notes, s.active,
          s.created_at AS "createdAt",
          (SELECT COALESCE(SUM(p.amount - p.paid_amount), 0)::numeric FROM payables p
            WHERE p.supplier_id = s.id AND p.status IN ('open', 'partial')) AS "openPayables",
          (SELECT MAX(g.received_at) FROM goods_receipts g WHERE g.supplier_id = s.id AND g.status = 'posted') AS "lastPurchaseAt"
        FROM suppliers s
        """;

    /** Busca por razão social, nome fantasia (texto em minúsculas, com %) ou parte do CNPJ; só os ativos, se pedir. */
    @NativeQuery(FORNECEDOR + """
        WHERE (CAST(:texto AS text) IS NULL OR LOWER(s.legal_name) LIKE CAST(:texto AS text)
            OR LOWER(COALESCE(s.trade_name, '')) LIKE CAST(:texto AS text) OR s.cnpj LIKE '%' || CAST(:numeros AS text) || '%')
          AND (NOT :soAtivos OR s.active = TRUE)
        ORDER BY COALESCE(s.trade_name, s.legal_name)""")
    List<FornecedorResponse> listar(String texto, String numeros, boolean soAtivos);

    @NativeQuery(FORNECEDOR + " WHERE s.id = CAST(:id AS uuid)")
    Optional<FornecedorResponse> buscar(String id);
}
