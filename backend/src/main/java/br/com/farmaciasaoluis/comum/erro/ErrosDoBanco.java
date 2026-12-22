package br.com.farmaciasaoluis.comum.erro;

import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.postgresql.util.PSQLException;
import org.springframework.stereotype.Component;

/**
 * Traduz os erros do PostgreSQL em mensagens para a tela, pelo código padrão (SQLSTATE).
 * Lista dos códigos: https://www.postgresql.org/docs/current/errcodes-appendix.html
 */
@Component
class ErrosDoBanco {

    private final Map<String, String> repetidos = new HashMap<>();

    ErrosDoBanco(List<RegistrosRepetidos> modulos) {
        modulos.forEach(modulo -> repetidos.putAll(modulo.mensagens()));
    }

    /** A resposta para um erro que veio do banco; vazio quando não veio dele ou quando é uma falha nossa (SQL errado...). */
    Optional<Resposta> traduzir(Throwable erro) {
        SQLException sql = causaNoBanco(erro);
        if (sql == null) return Optional.empty();
        String codigo = sql.getSQLState() == null ? "" : sql.getSQLState();
        if (semConexao(sql, codigo)) {
            return resposta(503, "O banco de dados não respondeu. Confira se o PostgreSQL está ligado e tente de novo.");
        }
        return switch (codigo) {
            case "23505" -> resposta(409, repetidos.getOrDefault(restricao(sql), "Já existe um registro com esses dados."));
            case "23503" -> resposta(409, "Este registro está relacionado a outros dados e não pode ser removido.");
            case "40001", "40P01", "55P03" -> resposta(409, "Outra operação estava usando estes dados. Tente de novo.");
            case "23502", "23514" -> resposta(400, "Os dados informados são inválidos.");
            // Classe 22: valor que não cabe ou não combina com a coluna.
            default -> codigo.startsWith("22") ? resposta(400, "Os dados informados são inválidos.") : Optional.empty();
        };
    }

    /** Banco desligado: sem conexão nova (Hikari), conexão recusada (08) ou derrubada no meio da operação (57P e "is closed"). */
    private static boolean semConexao(SQLException sql, String codigo) {
        return sql instanceof SQLTransientConnectionException || codigo.startsWith("08") || codigo.startsWith("57P")
            || "Connection is closed".equals(sql.getMessage());
    }

    record Resposta(int status, String mensagem) {
    }

    private static Optional<Resposta> resposta(int status, String mensagem) {
        return Optional.of(new Resposta(status, mensagem));
    }

    private static String restricao(SQLException sql) {
        return sql instanceof PSQLException psql && psql.getServerErrorMessage() != null ? psql.getServerErrorMessage().getConstraint() : null;
    }

    private static SQLException causaNoBanco(Throwable erro) {
        for (Throwable atual = erro; atual != null; atual = atual.getCause()) {
            if (atual instanceof SQLException sql) return sql;
        }
        return null;
    }
}
