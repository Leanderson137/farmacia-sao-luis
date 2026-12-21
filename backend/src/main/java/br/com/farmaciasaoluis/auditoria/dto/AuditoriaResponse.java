package br.com.farmaciasaoluis.auditoria.dto;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonRawValue;

/** Um registro da trilha de auditoria, como a tela recebe. O antes/depois já é JSON e vai como está. */
public record AuditoriaResponse(
    String id,
    String action,
    String entity,
    String entityId,
    @JsonRawValue String before,
    @JsonRawValue String after,
    Instant createdAt,
    String userName) {
}
