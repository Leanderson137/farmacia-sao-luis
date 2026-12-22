package br.com.farmaciasaoluis.configuracoes.backup;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.erro.FalhaInternaException;
import br.com.farmaciasaoluis.comum.erro.NaoEncontradoException;
import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.configuracoes.backup.dto.BackupArquivoResponse;

/**
 * A pasta onde os backups ficam: acha, lista, nomeia e apaga os arquivos. O nome de cada arquivo diz a data, a hora e o
 * tipo (ex.: farmacia-sao-luis_2026-12-21_20-01-51_automatico.backup).
 */
final class PastaDeBackups {

    static final String MANUAL = "manual";
    static final String AUTOMATICO = "automatico";
    static final String ANTES_DE_RESTAURAR = "antes-de-restaurar";
    static final String ENVIADO = "enviado";

    private static final Logger log = LoggerFactory.getLogger(PastaDeBackups.class);
    private static final String PASTA_PADRAO = "Backups Farmacia Sao Luis";
    private static final DateTimeFormatter CARIMBO = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");
    private static final Pattern NOME = Pattern.compile(
        "^farmacia-sao-luis_(\\d{4}-\\d{2}-\\d{2}_\\d{2}-\\d{2}-\\d{2})(?:-(\\d+))?_(manual|automatico|antes-de-restaurar|enviado)\\.backup$");
    /** O tipo no nome do arquivo → o tipo que a tela recebe. */
    private static final Map<String, String> TIPOS = Map.of(MANUAL, "manual", AUTOMATICO, "automatic",
        ANTES_DE_RESTAURAR, "before_restore", ENVIADO, "uploaded");

    private final Path caminho;

    private PastaDeBackups(Path caminho) {
        this.caminho = caminho;
    }

    /** A pasta escolhida na configuração ou, sem escolha, a padrão. */
    static PastaDeBackups de(BackupEntity config) {
        return new PastaDeBackups(config.getPasta() != null ? Path.of(config.getPasta()) : padrao());
    }

    /** Dentro do OneDrive, se o computador tiver (assim os arquivos vão também para a nuvem); senão, na pasta do usuário. */
    private static Path padrao() {
        Path casa = Path.of(System.getProperty("user.home"));
        try (Stream<Path> itens = Files.list(casa)) {
            return itens.filter(Files::isDirectory).filter(p -> p.getFileName().toString().startsWith("OneDrive"))
                .sorted().findFirst().orElse(casa).resolve(PASTA_PADRAO);
        } catch (IOException | RuntimeException e) {
            log.warn("Não foi possível procurar o OneDrive em {}: os backups ficam na pasta do usuário", casa, e);
            return casa.resolve(PASTA_PADRAO);
        }
    }

    /** Recusa uma pasta em que não dá para gravar (caminho errado, disco desconectado, sem permissão). */
    static void conferir(String texto) {
        Path pasta;
        try {
            pasta = Path.of(texto);
        } catch (RuntimeException e) {
            throw new ApiException("O caminho da pasta é inválido.");
        }
        if (!pasta.isAbsolute()) throw new ApiException("Informe o caminho completo da pasta (ex.: D:\\Backups).");
        try {
            Files.createDirectories(pasta);
            Files.delete(Files.createTempFile(pasta, ".teste-", ".tmp"));
        } catch (IOException | RuntimeException e) {
            throw new ApiException("Não foi possível salvar arquivos nesta pasta. Confira o caminho e se o disco está conectado.");
        }
    }

    Path caminho() {
        return caminho;
    }

    /** Os arquivos de backup, do mais novo para o mais antigo. Pasta que ainda não existe é uma pasta sem backups. */
    List<Path> arquivos() {
        if (!Files.isDirectory(caminho)) return List.of();
        try (Stream<Path> itens = Files.list(caminho)) {
            return itens.filter(p -> NOME.matcher(nome(p)).matches() && Files.isRegularFile(p))
                .sorted(Comparator.comparing((Path p) -> ordem(nome(p))).reversed()).toList();
        } catch (IOException e) {
            throw new FalhaInternaException("Não foi possível ler a pasta de backups (" + caminho + "). Confira se o disco está conectado.", e);
        }
    }

    /** O arquivo com esse nome. Só aceita nomes de backup: assim ninguém chega a outro arquivo do computador. */
    Path arquivo(String nome) {
        Path arquivo = nome != null && NOME.matcher(nome).matches() ? caminho.resolve(nome) : null;
        if (arquivo == null || !Files.isRegularFile(arquivo)) throw new NaoEncontradoException("Backup não encontrado.");
        return arquivo;
    }

    /** O caminho de um backup novo, com a data e a hora de agora (cria a pasta se precisar). */
    Path novo(String tipo) throws IOException {
        Files.createDirectories(caminho);
        String carimbo = LocalDateTime.now(Datas.FUSO).format(CARIMBO);
        Path arquivo = caminho.resolve("farmacia-sao-luis_" + carimbo + "_" + tipo + ".backup");
        for (int i = 1; Files.exists(arquivo); i++) {
            arquivo = caminho.resolve("farmacia-sao-luis_" + carimbo + "-" + i + "_" + tipo + ".backup");
        }
        return arquivo;
    }

    /** Mantém só os N backups automáticos mais novos. Os manuais e os de antes de restaurar não são apagados sozinhos. */
    void apagarAutomaticosAntigos(int manter) {
        arquivos().stream().filter(p -> AUTOMATICO.equals(tipo(nome(p)))).skip(manter).forEach(PastaDeBackups::apagarSeExistir);
    }

    static BackupArquivoResponse descrever(Path arquivo) {
        String nome = nome(arquivo);
        try {
            return new BackupArquivoResponse(nome, Files.size(arquivo), criadoEm(nome), TIPOS.get(tipo(nome)), ArquivoProtegido.protegido(arquivo));
        } catch (IOException e) {
            // Um arquivo que não abre (ex.: ainda só na nuvem do OneDrive) não pode esconder os outros da lista.
            log.warn("Não foi possível ler o backup {}", arquivo, e);
            return new BackupArquivoResponse(nome, 0, criadoEm(nome), TIPOS.get(tipo(nome)), false);
        }
    }

    /** A data e a hora do backup, como aparecem nas mensagens ("21/12/2026 às 20:01"). */
    static String quando(Path arquivo) {
        Instant criado = criadoEm(nome(arquivo));
        return criado == null ? nome(arquivo) : criado.atZone(Datas.FUSO).format(DATA_HORA);
    }

    static void apagarSeExistir(Path arquivo) {
        try {
            Files.deleteIfExists(arquivo);
        } catch (IOException e) {
            log.warn("Não foi possível apagar {}: {}", arquivo, e.getMessage());
        }
    }

    private static String nome(Path arquivo) {
        return arquivo.getFileName().toString();
    }

    /** Data e hora do nome; arquivos do mesmo segundo ganham -1, -2...: o maior é o mais novo. */
    private static String ordem(String nome) {
        Matcher m = NOME.matcher(nome);
        if (!m.matches()) return nome;
        return m.group(1) + String.format("%04d", m.group(2) == null ? 0 : Integer.parseInt(m.group(2)));
    }

    private static String tipo(String nome) {
        Matcher m = NOME.matcher(nome);
        return m.matches() ? m.group(3) : null;
    }

    private static Instant criadoEm(String nome) {
        Matcher m = NOME.matcher(nome);
        return m.matches() ? LocalDateTime.parse(m.group(1), CARIMBO).atZone(Datas.FUSO).toInstant() : null;
    }
}
