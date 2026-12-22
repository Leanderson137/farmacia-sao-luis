package br.com.farmaciasaoluis.configuracoes.backup.dto;

import org.hibernate.validator.constraints.Range;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Configuração do backup (o formulário inteiro). Pasta vazia usa a pasta padrão.
 * Senha: vazia mantém a atual; removePassword = true tira a senha (os próximos arquivos saem sem proteção).
 */
public record BackupConfigRequest(
    @Size(max = 500, message = "A pasta deve ter no máximo 500 caracteres.")
    String folder,

    @NotNull(message = "Informe se o backup automático fica ligado.")
    Boolean automatic,

    @NotNull(message = "Informe o horário do backup automático.")
    @Pattern(regexp = "^([01][0-9]|2[0-3]):[0-5][0-9]$", message = "Informe o horário no formato 00:00.")
    String dailyTime,

    @NotNull(message = "Informe quantos backups automáticos manter.")
    @Range(min = 1, max = 365, message = "Mantenha de 1 a 365 backups automáticos.")
    Integer keepCount,

    @Size(min = 6, max = 100, message = "A senha deve ter de 6 a 100 caracteres.")
    String password,

    Boolean removePassword
) {
}
