package br.com.farmaciasaoluis.comum.erro;

import java.util.Map;

/**
 * O que dizer quando o banco recusa um registro repetido. Cada módulo declara as suas regras de unicidade
 * (nome da restrição no banco → mensagem), e o {@link ErrosDoBanco} usa todas, sem conhecer módulo nenhum.
 */
public interface RegistrosRepetidos {

    Map<String, String> mensagens();
}
