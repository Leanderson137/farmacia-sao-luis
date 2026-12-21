package br.com.farmaciasaoluis.estoque.validade;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.NativeQuery;

import br.com.farmaciasaoluis.estoque.validade.dto.AlertaResponse;

/** Acesso aos alertas de validade. As rotinas atualizam muitos lotes de uma vez, por isso são escritas em SQL. */
interface AlertaRepository extends JpaRepository<AlertaEntity, UUID> {

    /** Recalcula a situação de validade de todos os lotes não descartados. Devolve quantos mudaram. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @NativeQuery("""
        UPDATE lots l SET status = x.next_status, updated_at = NOW()
        FROM (
          SELECT l2.id,
            CASE
              WHEN l2.expiration_date < CURRENT_DATE THEN 'expired'
              WHEN l2.expiration_date <= CURRENT_DATE + p.alert_days_before_expiry THEN 'expiring_soon'
              ELSE 'active'
            END AS next_status
          FROM lots l2 JOIN products p ON p.id = l2.product_id
          WHERE l2.status <> 'discarded'
        ) x
        WHERE l.id = x.id AND l.status <> x.next_status""")
    int atualizarSituacaoDosLotes();

    /** Cria um alerta por lote e nível (sem repetir): critical quando já venceu ou falta 1/3 do prazo de alerta. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @NativeQuery("""
        INSERT INTO alerts (lot_id, level)
        SELECT l.id,
          CASE
            WHEN l.expiration_date < CURRENT_DATE
              OR l.expiration_date <= CURRENT_DATE + GREATEST(1, p.alert_days_before_expiry / 3) THEN 'critical'
            ELSE 'attention'
          END
        FROM lots l JOIN products p ON p.id = l.product_id
        WHERE l.status IN ('expiring_soon', 'expired') AND l.quantity > 0
        ON CONFLICT (lot_id, level) DO NOTHING""")
    int criarAlertas();

    /** Alertas de lotes que ainda têm saldo, do mais recente para o mais antigo. */
    @NativeQuery("""
        SELECT a.id::text AS id, a.level, a.seen, a.triggered_at AS "triggeredAt",
          l.id::text AS "lotId", l.lot_number AS "lotNumber", l.expiration_date::text AS "expirationDate", l.quantity,
          p.id::text AS "productId", p.name AS "productName"
        FROM alerts a JOIN lots l ON l.id = a.lot_id JOIN products p ON p.id = l.product_id
        WHERE l.quantity > 0
          AND (CAST(:visto AS text) IS NULL OR a.seen = CAST(:visto AS boolean))
          AND (CAST(:nivel AS text) IS NULL OR a.level = CAST(:nivel AS text))
        ORDER BY a.triggered_at DESC""")
    List<AlertaResponse> listar(String visto, String nivel);

    @Modifying
    @NativeQuery("UPDATE alerts SET seen = TRUE, updated_at = NOW() WHERE seen = FALSE")
    int marcarTodosComoVistos();
}
