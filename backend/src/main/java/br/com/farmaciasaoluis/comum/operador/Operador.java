package br.com.farmaciasaoluis.comum.operador;

import java.util.UUID;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * O sistema não tem login: toda operação é registrada em nome do operador único da farmácia
 * (o primeiro usuário ativo). Ele aparece em auditoria, vendas, movimentações de estoque e lançamentos financeiros.
 */
@Component
public class Operador {

    private final JdbcClient jdbc;

    public Operador(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** O id do operador (cria o usuário da farmácia na primeira vez). */
    public UUID usuarioId() {
        return jdbc.sql("SELECT id FROM users WHERE active ORDER BY created_at LIMIT 1").query(UUID.class).optional()
            .orElseGet(() -> jdbc.sql("""
                    INSERT INTO users (name, email, password_hash) VALUES ('Farmácia São Luís', 'sistema@farmaciasaoluis.local', '!')
                    RETURNING id""").query(UUID.class).single());
    }
}
