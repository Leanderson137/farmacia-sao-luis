package br.com.farmaciasaoluis.configuracoes.backup.dto;

import java.util.List;

/** Tela de backup: a configuração e os arquivos da pasta, do mais novo para o mais antigo. */
public record BackupsResponse(
    BackupConfigResponse settings,
    List<BackupArquivoResponse> files
) {
}
