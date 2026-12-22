package br.com.farmaciasaoluis.configuracoes.backup;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import javax.sql.DataSource;

import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import br.com.farmaciasaoluis.config.Config;
import com.zaxxer.hikari.HikariDataSource;

/**
 * Roda o pg_dump (gera o backup) e o pg_restore (devolve um backup ao banco), os programas oficiais do PostgreSQL.
 * Eles vêm junto com o PostgreSQL instalado no computador; o sistema procura a versão igual à do banco
 * (no Windows, em C:\Program Files\PostgreSQL\NN\bin). Para indicar outra pasta, use PG_BIN no backend/.env.
 */
@Component
class FerramentasDoPostgres {

    private static final boolean WINDOWS = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");
    private static final long LIMITE_MINUTOS = 60;

    private final DataSource dataSource;
    private final Environment env;
    private final JdbcClient jdbc;

    FerramentasDoPostgres(DataSource dataSource, Environment env, JdbcClient jdbc) {
        this.dataSource = dataSource;
        this.env = env;
        this.jdbc = jdbc;
    }

    /** Pasta onde estão o pg_dump e o pg_restore, ou null se não foram encontrados. */
    Path pasta() {
        for (Path pasta : candidatas()) {
            if (executavel(pasta, "pg_dump") && executavel(pasta, "pg_restore")) return pasta;
        }
        return null;
    }

    /** Gera o backup completo do banco no arquivo (formato do pg_dump, já compactado). */
    void exportar(Path arquivo) throws IOException {
        List<String> comando = new ArrayList<>(List.of(programa("pg_dump"), "--format=custom", "--no-owner", "--no-privileges",
            // a configuração do backup (com a senha) é deste computador: não vai dentro do arquivo
            "--exclude-table-data=public.backup_settings", "--file=" + arquivo));
        comando.addAll(conexao());
        rodar(comando, "gerar o backup");
    }

    /** Devolve ao banco (vazio) o conteúdo de um arquivo gerado pelo pg_dump, tudo numa única transação. */
    void importar(Path arquivo) throws IOException {
        List<String> comando = new ArrayList<>(List.of(programa("pg_restore"), "--no-owner", "--no-privileges",
            "--exit-on-error", "--single-transaction"));
        comando.addAll(conexao());
        comando.add(arquivo.toString());
        rodar(comando, "restaurar o backup");
    }

    /** As conexões abertas guardam informações das tabelas antigas: depois de restaurar, o sistema abre conexões novas. */
    void renovarConexoes() {
        if (dataSource instanceof HikariDataSource hikari && hikari.getHikariPoolMXBean() != null) {
            hikari.getHikariPoolMXBean().softEvictConnections();
        }
    }

    private String programa(String nome) throws IOException {
        Path pasta = pasta();
        if (pasta == null) {
            throw new IOException("Não encontrei o " + nome + ", que vem junto com o PostgreSQL. "
                + "Indique a pasta \"bin\" do PostgreSQL em PG_BIN no arquivo backend/.env "
                + "(ex.: PG_BIN=C:\\Program Files\\PostgreSQL\\18\\bin).");
        }
        return pasta.resolve(WINDOWS ? nome + ".exe" : nome).toString();
    }

    /** Endereço, usuário e banco, lidos da mesma conexão que o sistema usa. */
    private List<String> conexao() {
        HikariDataSource hikari = (HikariDataSource) dataSource;
        URI uri = URI.create(hikari.getJdbcUrl().replaceFirst("^jdbc:postgresql://", "http://"));
        String banco = uri.getPath().replaceFirst("^/", "");
        return List.of("--host=" + uri.getHost(), "--port=" + (uri.getPort() > 0 ? uri.getPort() : 5432),
            "--username=" + hikari.getUsername(), "--dbname=" + banco, "--no-password");
    }

    private void rodar(List<String> comando, String tarefa) throws IOException {
        ProcessBuilder builder = new ProcessBuilder(comando).redirectErrorStream(true);
        String senha = ((HikariDataSource) dataSource).getPassword();
        if (senha != null) builder.environment().put("PGPASSWORD", senha);
        builder.environment().put("PGCONNECT_TIMEOUT", "15");
        Process processo = builder.start();
        StringBuilder saida = new StringBuilder();
        Thread leitor = Thread.ofVirtual().start(() -> ler(processo.getInputStream(), saida));
        try {
            if (!processo.waitFor(LIMITE_MINUTOS, TimeUnit.MINUTES)) {
                processo.destroyForcibly();
                throw new IOException("O PostgreSQL demorou mais de " + LIMITE_MINUTOS + " minutos para " + tarefa + ".");
            }
            leitor.join(5000);
        } catch (InterruptedException e) {
            processo.destroyForcibly();
            Thread.currentThread().interrupt();
            throw new IOException("A tarefa foi interrompida.", e);
        }
        if (processo.exitValue() != 0) {
            String detalhe = saida.toString().strip();
            if (detalhe.length() > 600) detalhe = "…" + detalhe.substring(detalhe.length() - 600);
            throw new IOException("O PostgreSQL não conseguiu " + tarefa + (detalhe.isEmpty() ? "." : ": " + detalhe));
        }
    }

    private static void ler(InputStream entrada, StringBuilder saida) {
        try (entrada) {
            String texto = new String(entrada.readAllBytes(), StandardCharsets.UTF_8);
            synchronized (saida) {
                saida.append(texto);
            }
        } catch (IOException e) {
            // a saída é só para a mensagem de erro
        }
    }

    /** Onde procurar, na ordem: PG_BIN, a pasta da versão do banco, outras versões mais novas e o PATH. */
    private List<Path> candidatas() {
        Set<Path> pastas = new LinkedHashSet<>();
        String configurada = Config.get(env, "PG_BIN");
        if (configurada != null) pastas.add(Path.of(configurada));
        int versao = versaoDoBanco();
        for (Path raiz : raizes()) {
            if (versao > 0) pastas.add(raiz.resolve(String.valueOf(versao)).resolve("bin"));
            pastas.addAll(outrasVersoes(raiz, versao));
        }
        String path = System.getenv("PATH");
        if (path != null) {
            for (String pasta : path.split(File.pathSeparator)) {
                if (!pasta.isBlank()) pastas.add(Path.of(pasta.trim()));
            }
        }
        return new ArrayList<>(pastas);
    }

    private static List<Path> raizes() {
        if (WINDOWS) {
            List<Path> raizes = new ArrayList<>();
            for (String variavel : List.of("ProgramFiles", "ProgramW6432", "ProgramFiles(x86)")) {
                String valor = System.getenv(variavel);
                if (valor != null) raizes.add(Path.of(valor, "PostgreSQL"));
            }
            raizes.add(Path.of("C:\\Program Files\\PostgreSQL"));
            return raizes;
        }
        return List.of(Path.of("/usr/lib/postgresql"), Path.of("/Library/PostgreSQL"), Path.of("/opt/homebrew/opt"));
    }

    /** Pastas NN/bin com versão igual ou mais nova que a do banco (o pg_dump não pode ser mais antigo que o banco). */
    private static List<Path> outrasVersoes(Path raiz, int versaoMinima) {
        if (!Files.isDirectory(raiz)) return List.of();
        try (Stream<Path> itens = Files.list(raiz)) {
            return itens.filter(p -> p.getFileName().toString().matches("\\d+"))
                .filter(p -> Integer.parseInt(p.getFileName().toString()) >= versaoMinima)
                .sorted(Comparator.comparingInt((Path p) -> Integer.parseInt(p.getFileName().toString())).reversed())
                .map(p -> p.resolve("bin")).toList();
        } catch (IOException | RuntimeException e) {
            return List.of();
        }
    }

    private int versaoDoBanco() {
        try {
            Integer numero = jdbc.sql("SELECT current_setting('server_version_num')::int").query(Integer.class).single();
            return numero / 10000;
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private static boolean executavel(Path pasta, String nome) {
        Path arquivo = pasta.resolve(WINDOWS ? nome + ".exe" : nome);
        return Files.isRegularFile(arquivo) && Files.isExecutable(arquivo);
    }
}
