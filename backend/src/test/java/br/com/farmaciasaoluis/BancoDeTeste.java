package br.com.farmaciasaoluis;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;

/** Banco usado pelos testes (TEST_DATABASE_URL no .env). É APAGADO a cada execução. Nunca aponta para o banco principal. */
final class BancoDeTeste {

    private BancoDeTeste() {
    }

    static String url() {
        String url = System.getenv("TEST_DATABASE_URL");
        if (url == null) url = fromDotEnv("TEST_DATABASE_URL");
        if (url == null || url.isBlank()) {
            throw new IllegalStateException("Defina TEST_DATABASE_URL no backend/.env para rodar os testes (o banco é apagado).");
        }
        String main = System.getenv("DATABASE_URL") != null ? System.getenv("DATABASE_URL") : fromDotEnv("DATABASE_URL");
        if (url.equals(main)) throw new IllegalStateException("TEST_DATABASE_URL não pode ser o banco principal.");
        return url;
    }

    private static String fromDotEnv(String key) {
        Path env = Path.of(".env");
        if (!Files.exists(env)) return null;
        try (var reader = Files.newBufferedReader(env)) {
            Properties properties = new Properties();
            properties.load(reader);
            String value = properties.getProperty(key);
            if (value == null) return null;
            value = value.trim();
            if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) value = value.substring(1, value.length() - 1);
            return value.isEmpty() ? null : value;
        } catch (IOException e) {
            return null;
        }
    }

    /** Apaga todas as tabelas do banco de teste; as migrações recriam tudo quando o sistema sobe. */
    static void apagar() {
        URI uri = URI.create(url().replaceFirst("^postgres(ql)?://", "http://"));
        String info = uri.getUserInfo() == null ? "" : uri.getUserInfo();
        String user = info.contains(":") ? info.substring(0, info.indexOf(':')) : info;
        String password = info.contains(":") ? info.substring(info.indexOf(':') + 1) : null;
        String jdbc = "jdbc:postgresql://" + uri.getHost() + ":" + (uri.getPort() > 0 ? uri.getPort() : 5432) + uri.getPath();
        try (Connection connection = DriverManager.getConnection(jdbc, user, password == null || password.isEmpty() ? null : password);
             Statement statement = connection.createStatement()) {
            statement.execute("DROP SCHEMA public CASCADE; CREATE SCHEMA public;");
        } catch (SQLException e) {
            throw new IllegalStateException("Não foi possível preparar o banco de teste: " + e.getMessage(), e);
        }
    }
}
