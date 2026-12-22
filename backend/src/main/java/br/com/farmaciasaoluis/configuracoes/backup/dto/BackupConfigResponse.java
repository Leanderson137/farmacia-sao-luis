package br.com.farmaciasaoluis.configuracoes.backup.dto;

import java.time.Instant;

import org.jspecify.annotations.Nullable;

/**
 * Configuração do backup como a tela mostra. A senha nunca é devolvida: só se existe (hasPassword).
 * tools: pasta onde estão o pg_dump e o pg_restore (null se não foram encontrados).
 */
public record BackupConfigResponse(
    String folder,
    boolean folderIsDefault,
    boolean automatic,
    String dailyTime,
    int keepCount,
    boolean hasPassword,
    @Nullable Instant lastAutomaticAt,
    @Nullable String lastStatus,
    @Nullable String lastMessage,
    @Nullable Instant nextAutomaticAt,
    @Nullable String tools
) {
}
