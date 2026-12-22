package br.com.farmaciasaoluis.configuracoes.backup.dto;

import java.time.Instant;

/** Um arquivo de backup da pasta. kind: manual, automatic, before_restore (feito antes de uma restauração) ou uploaded. */
public record BackupArquivoResponse(
    String name,
    long size,
    Instant createdAt,
    String kind,
    boolean isProtected
) {
}
