package br.com.farmaciasaoluis.auditoria;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;

import br.com.farmaciasaoluis.auditoria.dto.AuditoriaResponse;

interface AuditoriaRepository extends JpaRepository<AuditoriaEntity, Long> {

    /** Últimos registros, com o nome de quem fez. Filtros vazios (null) não filtram. */
    @NativeQuery("""
        SELECT a.id::text AS id, a.action, a.entity, a.entity_id AS "entityId",
          a.before_data::text AS "before", a.after_data::text AS "after", a.created_at AS "createdAt",
          u.name AS "userName"
        FROM audit_log a LEFT JOIN users u ON u.id = a.user_id
        WHERE (CAST(:entity AS text) IS NULL OR a.entity = CAST(:entity AS text))
          AND (CAST(:entityId AS text) IS NULL OR a.entity_id = CAST(:entityId AS text))
          AND (CAST(:userId AS text) IS NULL OR a.user_id = CAST(:userId AS uuid))
          AND (CAST(:start AS text) IS NULL OR a.created_at >= CAST(:start AS date))
          AND (CAST(:end AS text) IS NULL OR a.created_at < CAST(:end AS date) + INTERVAL '1 day')
        ORDER BY a.created_at DESC, a.id DESC
        LIMIT :limit""")
    List<AuditoriaResponse> listar(String entity, String entityId, String userId, String start, String end, int limit);
}
