package br.com.farmaciasaoluis.auditoria.dto;

import java.time.Instant;

import org.jspecify.annotations.Nullable;

import com.fasterxml.jackson.annotation.JsonRawValue;
import io.swagger.v3.oas.annotations.media.Schema;

/** Um registro da trilha de auditoria, como a tela recebe. O antes/depois já é JSON e vai como está. */
public record AuditoriaResponse(
    String id,
    String action,
    String entity,
    @Nullable String entityId,
    @JsonRawValue @Schema(implementation = Object.class) @Nullable String before,
    @JsonRawValue @Schema(implementation = Object.class) @Nullable String after,
    Instant createdAt,
    @Nullable String userName) {
}
