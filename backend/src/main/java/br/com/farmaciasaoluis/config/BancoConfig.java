package br.com.farmaciasaoluis.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import javax.sql.DataSource;

import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

import br.com.farmaciasaoluis.comum.util.Datas;
import com.zaxxer.hikari.HikariDataSource;

/**
 * Conexão com o PostgreSQL. Lê as variáveis do arquivo backend/.env:
 * DATABASE_URL (postgresql://usuario:senha@host:porta/banco) ou PGHOST, PGPORT, PGDATABASE, PGUSER e PGPASSWORD.
 */
@Configuration
public class BancoConfig {

    @Bean
    public DataSource dataSource(Environment env) {
        String url = Config.get(env, "DATABASE_URL");
        String jdbcUrl;
        String user;
        String password;
        if (url != null) {
            URI uri = URI.create(url.replaceFirst("^postgres(ql)?://", "http://"));
            String info = uri.getRawUserInfo() == null ? "" : uri.getRawUserInfo();
            int colon = info.indexOf(':');
            user = decode(colon >= 0 ? info.substring(0, colon) : info);
            password = colon >= 0 ? decode(info.substring(colon + 1)) : null;
            jdbcUrl = "jdbc:postgresql://" + uri.getHost() + ":" + (uri.getPort() > 0 ? uri.getPort() : 5432) + uri.getRawPath();
        } else {
            String database = Config.get(env, "PGDATABASE");
            user = Config.get(env, "PGUSER");
            if (database == null || user == null) {
                throw new IllegalStateException("Configure DATABASE_URL ou PGDATABASE, PGUSER e PGPASSWORD no arquivo .env");
            }
            password = Config.get(env, "PGPASSWORD");
            String host = Config.getOr(env, "PGHOST", "localhost");
            String port = Config.getOr(env, "PGPORT", "5432");
            jdbcUrl = "jdbc:postgresql://" + host + ":" + port + "/" + database;
        }
        // stringtype=unspecified: os parâmetros vão como texto sem tipo e o PostgreSQL decide pelo contexto.
        jdbcUrl += (jdbcUrl.contains("?") ? "&" : "?") + "stringtype=unspecified&ApplicationName=farmacia-sao-luis";
        HikariDataSource dataSource = DataSourceBuilder.create().type(HikariDataSource.class)
            .url(jdbcUrl).username(user).password(password == null || password.isEmpty() ? null : password).build();
        dataSource.setMaximumPoolSize(10);
        dataSource.setPoolName("farmacia");
        // Banco desligado: responde em 10 segundos, em vez de deixar a tela esperando meio minuto.
        dataSource.setConnectionTimeout(10_000);
        // O "hoje" do banco (CURRENT_DATE) é o da farmácia, qualquer que seja o fuso do computador.
        dataSource.setConnectionInitSql("SET TIME ZONE '" + Datas.FUSO + "'");
        return dataSource;
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }
}
