package br.com.farmaciasaoluis.configuracoes.backup.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Pedido para restaurar um backup. A palavra RESTAURAR confirma que todos os dados atuais serão trocados.
 * password: só para arquivo protegido com uma senha diferente da configurada (ex.: backup de outro computador).
 */
public record RestauracaoRequest(
    @NotNull(message = "Digite RESTAURAR para confirmar.")
    @Pattern(regexp = "^RESTAURAR$", message = "Digite RESTAURAR para confirmar.")
    String confirmation,

    @Size(max = 100, message = "A senha deve ter no máximo 100 caracteres.")
    String password
) {
}
