package br.com.farmaciasaoluis.config;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.output.MigrateResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Aplica as migrações do banco (src/main/resources/db/migration) ao iniciar, com o Flyway. */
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
        // "npm run tarefa -- bancoReset" apaga o banco antes de aplicar as migrações.
        if (!"bancoReset".equals(System.getProperty("tarefa"))) aplicar();
    }

    public int aplicar() {
        MigrateResult result = Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").load().migrate();
        if (result.migrationsExecuted > 0) log.info("{} migração(ões) aplicada(s).", result.migrationsExecuted);
        if (System.getProperty("tarefa") == null) log.info("PostgreSQL conectado e migrações em dia.");
        return result.migrationsExecuted;
    }

    /** Apaga TODAS as tabelas do schema public (usado pelo bancoReset e pela restauração de backup). */
    public void apagarTudo() {
        jdbc.execute("DROP SCHEMA public CASCADE; CREATE SCHEMA public;");
    }
}
