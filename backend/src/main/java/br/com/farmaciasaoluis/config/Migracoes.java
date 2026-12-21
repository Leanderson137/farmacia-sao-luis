package br.com.farmaciasaoluis.config;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.output.MigrateResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Aplica as migrações do banco (src/main/resources/db/migration) ao iniciar, com o Flyway.
 *
 * Bancos criados pelo sistema anterior (Node.js) já têm as migrações registradas na tabela schema_migrations:
 * nesse caso o Flyway só marca essas migrações como aplicadas (baseline) e segue a partir delas, sem mexer nos dados.
 */
@Component
public class Migracoes implements InitializingBean {

    private static final Logger log = LoggerFactory.getLogger(Migracoes.class);

    private final DataSource dataSource;
    private final JdbcTemplate jdbc;

    public Migracoes(DataSource dataSource, JdbcTemplate jdbc) {
        this.dataSource = dataSource;
        this.jdbc = jdbc;
    }

    @Override
    public void afterPropertiesSet() {
        // "npm run tarefa -- bancoReset" apaga o banco antes de aplicar as migrações (pode ser um banco antigo, sem controle).
        if (!"bancoReset".equals(System.getProperty("tarefa"))) aplicar();
    }

    public int aplicar() {
        Boolean legacy = jdbc.queryForObject(
            "SELECT to_regclass('public.schema_migrations') IS NULL AND to_regclass('public.users') IS NOT NULL "
                + "AND to_regclass('public.flyway_schema_history') IS NULL", Boolean.class);
        if (Boolean.TRUE.equals(legacy)) {
            throw new IllegalStateException("Este banco foi criado pela versão antiga (schema.sql) e não tem controle de migrações. "
                + "Como não há dados reais, recrie-o com \"npm run tarefa -- bancoReset --yes\" (apaga todos os dados do banco).");
        }
        Boolean fromNode = jdbc.queryForObject(
            "SELECT to_regclass('public.schema_migrations') IS NOT NULL AND to_regclass('public.flyway_schema_history') IS NULL",
            Boolean.class);
        if (Boolean.TRUE.equals(fromNode)) {
            Integer applied = jdbc.queryForObject(
                "SELECT COALESCE(MAX(substring(name FROM '^(\\d+)_')::int), 0) FROM schema_migrations", Integer.class);
            if (applied != null && applied > 0) {
                flyway().baselineVersion(String.valueOf(applied))
                    .baselineDescription("Migrações aplicadas pelo sistema anterior").load().baseline();
                log.info("Banco do sistema anterior reconhecido: migrações 1 a {} já estavam aplicadas.", applied);
            }
        }
        MigrateResult result = flyway().load().migrate();
        if (result.migrationsExecuted > 0) log.info("{} migração(ões) aplicada(s).", result.migrationsExecuted);
        if (System.getProperty("tarefa") == null) log.info("PostgreSQL conectado e migrações em dia.");
        return result.migrationsExecuted;
    }

    /** Apaga TODAS as tabelas do schema public. Uso apenas em desenvolvimento/testes. */
    public void apagarTudo() {
        jdbc.execute("DROP SCHEMA public CASCADE; CREATE SCHEMA public;");
    }

    private org.flywaydb.core.api.configuration.FluentConfiguration flyway() {
        return Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").baselineOnMigrate(false);
    }
}
