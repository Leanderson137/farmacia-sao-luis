package br.com.farmaciasaoluis.configuracoes.backup;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import br.com.farmaciasaoluis.auditoria.AuditoriaService;
import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.operador.Operador;
import br.com.farmaciasaoluis.comum.web.MensagemResponse;
import br.com.farmaciasaoluis.config.Migracoes;
import br.com.farmaciasaoluis.configuracoes.backup.dto.BackupArquivoResponse;
import br.com.farmaciasaoluis.configuracoes.backup.dto.BackupConfigRequest;
import br.com.farmaciasaoluis.configuracoes.backup.dto.BackupConfigResponse;
import br.com.farmaciasaoluis.configuracoes.backup.dto.BackupsResponse;
import br.com.farmaciasaoluis.configuracoes.backup.dto.RestauracaoRequest;

/**
 * Backup do banco: gera, lista, apaga e restaura os arquivos, e faz o backup automático uma vez por dia.
 *
 * O automático roda no horário configurado; se o computador estiver desligado nesse horário, roda assim que o
 * sistema for ligado. Antes de restaurar, o sistema sempre faz um backup dos dados atuais ("antes de restaurar"),
 * e, se a restauração falhar, devolve esses dados. Só um backup ou restauração roda por vez.
 */
@Service
class BackupService {

    private static final Logger log = LoggerFactory.getLogger(BackupService.class);
    private static final ZoneId FUSO = ZoneId.of("America/Fortaleza");
    private static final String PASTA_PADRAO = "Backups Farmacia Sao Luis";
    private static final DateTimeFormatter CARIMBO = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss");
    private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");
    private static final Pattern NOME = Pattern.compile(
        "^farmacia-sao-luis_(\\d{4}-\\d{2}-\\d{2}_\\d{2}-\\d{2}-\\d{2})(?:-(\\d+))?_(manual|automatico|antes-de-restaurar|enviado)\\.backup$");
    private static final Map<String, String> TIPOS = Map.of("manual", "manual", "automatico", "automatic",
        "antes-de-restaurar", "before_restore", "enviado", "uploaded");
    private static final byte[] ASSINATURA_PG_DUMP = "PGDMP".getBytes(StandardCharsets.US_ASCII);

    private final BackupRepository repository;
    private final FerramentasDoPostgres postgres;
    private final Migracoes migracoes;
    private final AuditoriaService auditoria;
    private final Operador operador;
    private final ReentrantLock emAndamento = new ReentrantLock();
    /** Depois de uma falha no automático, espera uma hora antes de tentar de novo. */
    private volatile Instant proximaTentativa = Instant.EPOCH;

    BackupService(BackupRepository repository, FerramentasDoPostgres postgres, Migracoes migracoes, AuditoriaService auditoria,
                  Operador operador) {
        this.repository = repository;
        this.postgres = postgres;
        this.migracoes = migracoes;
        this.auditoria = auditoria;
        this.operador = operador;
    }

    BackupsResponse listar() {
        BackupEntity config = repository.configuracao();
        return new BackupsResponse(resposta(config), arquivos(pasta(config)));
    }

    BackupConfigResponse configurar(BackupConfigRequest d, UUID usuarioId) {
        BackupEntity config = repository.configuracao();
        String pasta = d.folder() == null || d.folder().isBlank() ? null : d.folder().strip();
        if (pasta != null) conferirPasta(pasta);
        config.setPasta(pasta);
        config.setAutomatico(d.automatic());
        config.setHorario(d.dailyTime());
        config.setManter(d.keepCount());
        if (Boolean.TRUE.equals(d.removePassword())) config.setSenha(null);
        else if (d.password() != null && !d.password().isEmpty()) config.setSenha(d.password());
        repository.saveAndFlush(config);
        auditoria.registrar(usuarioId, "update", "backup_settings", "1", null, Map.of("folder", String.valueOf(pasta),
            "automatic", d.automatic(), "dailyTime", d.dailyTime(), "keepCount", d.keepCount(), "hasPassword", config.getSenha() != null));
        return resposta(config);
    }

    BackupArquivoResponse fazerAgora(UUID usuarioId) {
        Path arquivo = comTrava(() -> gerar("manual"));
        auditoria.registrar(usuarioId, "create", "backup", arquivo.getFileName().toString());
        return descrever(arquivo);
    }

    /** Backup automático: confere a cada minuto se já passou do horário e ainda não foi feito. */
    @Scheduled(initialDelay = 60_000, fixedDelay = 60_000)
    void rotina() {
        if (System.getProperty("tarefa") != null) return;
        try {
            BackupEntity config = repository.configuracao();
            if (!config.getAutomatico() || !pendente(config, ZonedDateTime.now(FUSO)) || Instant.now().isBefore(proximaTentativa)) return;
            if (!emAndamento.tryLock()) return;
            try {
                Path arquivo = gerar("automatico");
                apagarAntigos(arquivo.getParent(), config.getManter());
                registrarAutomatico(true, "Backup salvo: " + arquivo.getFileName());
                log.info("Backup automático salvo em {}", arquivo);
            } finally {
                emAndamento.unlock();
            }
        } catch (RuntimeException e) {
            proximaTentativa = Instant.now().plus(1, ChronoUnit.HOURS);
            log.warn("Backup automático falhou (nova tentativa em 1 hora): {}", e.getMessage());
            try {
                registrarAutomatico(false, e.getMessage());
            } catch (RuntimeException ignorada) {
                // o banco pode estar fora do ar: a mensagem já foi para o log
            }
        }
    }

    Path arquivo(String nome) {
        Path arquivo = resolver(nome);
        if (!Files.isRegularFile(arquivo)) throw new ApiException("Backup não encontrado.", 404);
        return arquivo;
    }

    MensagemResponse apagar(String nome, UUID usuarioId) {
        Path arquivo = arquivo(nome);
        try {
            Files.delete(arquivo);
        } catch (IOException e) {
            throw new ApiException("Não foi possível apagar o arquivo: " + e.getMessage());
        }
        auditoria.registrar(usuarioId, "delete", "backup", nome);
        return new MensagemResponse("Backup apagado.");
    }

    /** Guarda na pasta um backup trazido de outro lugar (ex.: do computador antigo), para poder restaurá-lo. */
    BackupArquivoResponse receber(byte[] conteudo, UUID usuarioId) {
        if (conteudo == null || conteudo.length == 0) throw new ApiException("Selecione o arquivo do backup.");
        if (!comeca(conteudo, ASSINATURA_PG_DUMP) && !comeca(conteudo, "FSL-BACKUP-1".getBytes(StandardCharsets.US_ASCII))) {
            throw new ApiException("Este arquivo não é um backup da Farmácia São Luís.");
        }
        Path destino = novoArquivo(pasta(repository.configuracao()), "enviado");
        try {
            Files.write(destino, conteudo);
        } catch (IOException e) {
            throw new ApiException("Não foi possível guardar o arquivo na pasta de backups: " + e.getMessage(), 500);
        }
        auditoria.registrar(usuarioId, "upload", "backup", destino.getFileName().toString());
        return descrever(destino);
    }

    /** Troca TODOS os dados do banco pelos do backup. Antes, salva um backup dos dados atuais. */
    MensagemResponse restaurar(String nome, RestauracaoRequest d) {
        Path origem = arquivo(nome);
        return comTrava(() -> {
            BackupEntity config = repository.configuracao();
            BackupEntity guardada = config.copia();
            Path aberto = null;
            Path seguranca = null;
            Path segurancaAberta = null;
            try {
                aberto = abrir(origem, d.password() != null && !d.password().isEmpty() ? d.password() : config.getSenha());
                seguranca = gerar("antes-de-restaurar");
                segurancaAberta = abrir(seguranca, guardada.getSenha());
                try {
                    migracoes.apagarTudo();
                    postgres.importar(aberto);
                } catch (IOException | RuntimeException falha) {
                    voltar(segurancaAberta, seguranca);
                    depoisDeTrocarOsDados(guardada);
                    throw new ApiException("Não foi possível restaurar este backup. Os dados anteriores foram mantidos. "
                        + falha.getMessage());
                }
                depoisDeTrocarOsDados(guardada);
                auditoria.registrar(operador.usuarioId(), "restore", "backup", nome);
                return new MensagemResponse("Backup de " + quando(origem) + " restaurado. Os dados que estavam no sistema foram "
                    + "salvos antes, no backup \u201CAntes de restaurar\u201D de " + quando(seguranca) + ".");
            } finally {
                apagarTemporario(aberto, origem);
                apagarTemporario(segurancaAberta, seguranca);
            }
        });
    }

    // ---------------------------------------------------------------------------------------------

    /** Gera um backup na pasta configurada (com senha, se houver). Chamar só com a trava. */
    private Path gerar(String tipo) {
        BackupEntity config = repository.configuracao();
        Path pasta = pasta(config);
        Path destino = novoArquivo(pasta, tipo);
        Path parcial = pasta.resolve(destino.getFileName() + ".parcial");
        Path cifrado = pasta.resolve(destino.getFileName() + ".cifrando");
        try {
            Files.createDirectories(pasta);
            postgres.exportar(parcial);
            if (config.getSenha() != null) {
                ArquivoProtegido.proteger(parcial, cifrado, config.getSenha());
                Files.move(cifrado, destino, StandardCopyOption.ATOMIC_MOVE);
            } else {
                Files.move(parcial, destino, StandardCopyOption.ATOMIC_MOVE);
            }
            return destino;
        } catch (IOException e) {
            throw new ApiException(e.getMessage() == null ? "Não foi possível gerar o backup." : e.getMessage(), 500);
        } finally {
            apagarSilencioso(parcial);
            apagarSilencioso(cifrado);
        }
    }

    /** O arquivo pronto para o pg_restore: o próprio, ou uma cópia aberta com a senha (apagada depois). */
    private Path abrir(Path arquivo, String senha) {
        try {
            Path pronto = arquivo;
            if (ArquivoProtegido.protegido(arquivo)) {
                if (senha == null || senha.isEmpty()) {
                    throw new ApiException("Este backup é protegido por senha. Informe a senha usada quando ele foi feito.");
                }
                pronto = arquivo.resolveSibling(arquivo.getFileName() + ".abrindo");
                try {
                    ArquivoProtegido.abrir(arquivo, pronto, senha);
                } catch (ArquivoProtegido.SenhaIncorreta e) {
                    apagarSilencioso(pronto);
                    throw new ApiException(e.getMessage());
                }
            }
            try (InputStream entrada = Files.newInputStream(pronto)) {
                if (!Arrays.equals(entrada.readNBytes(ASSINATURA_PG_DUMP.length), ASSINATURA_PG_DUMP)) {
                    if (pronto != arquivo) apagarSilencioso(pronto);
                    throw new ApiException("Este arquivo não é um backup válido.");
                }
            }
            return pronto;
        } catch (IOException e) {
            throw new ApiException("Não foi possível ler o backup: " + e.getMessage(), 500);
        }
    }

    /** A restauração falhou: devolve os dados que estavam no sistema. */
    private void voltar(Path segurancaAberta, Path seguranca) {
        try {
            migracoes.apagarTudo();
            postgres.importar(segurancaAberta);
        } catch (IOException | RuntimeException e) {
            log.error("Não foi possível voltar os dados anteriores depois de uma restauração com erro", e);
            throw new ApiException("A restauração falhou e não foi possível voltar os dados anteriores automaticamente. "
                + "Eles estão salvos no backup " + seguranca.getFileName() + ": restaure-o antes de continuar usando o sistema.", 500);
        }
    }

    /** Depois de trocar os dados: conexões novas, migrações em dia e a configuração do backup deste computador de volta. */
    private void depoisDeTrocarOsDados(BackupEntity guardada) {
        postgres.renovarConexoes();
        migracoes.aplicar();
        BackupEntity config = repository.findById(BackupEntity.ID).orElseGet(BackupEntity::new);
        config.setPasta(guardada.getPasta());
        config.setAutomatico(guardada.getAutomatico());
        config.setHorario(guardada.getHorario());
        config.setManter(guardada.getManter());
        config.setSenha(guardada.getSenha());
        config.setUltimoAutomaticoEm(guardada.getUltimoAutomaticoEm());
        config.setUltimaSituacao(guardada.getUltimaSituacao());
        config.setUltimaMensagem(guardada.getUltimaMensagem());
        repository.saveAndFlush(config);
    }

    private void registrarAutomatico(boolean ok, String mensagem) {
        BackupEntity config = repository.configuracao();
        if (ok) config.setUltimoAutomaticoEm(ZonedDateTime.now(FUSO).toOffsetDateTime());
        config.setUltimaSituacao(ok ? "ok" : "error");
        config.setUltimaMensagem(mensagem);
        repository.saveAndFlush(config);
        if (ok) proximaTentativa = Instant.EPOCH;
    }

    /** Mantém só os N backups automáticos mais novos. Os manuais e os de antes de restaurar não são apagados sozinhos. */
    private void apagarAntigos(Path pasta, int manter) {
        List<Path> automaticos = listarArquivos(pasta).stream()
            .filter(p -> "automatico".equals(tipo(p.getFileName().toString()))).toList();
        automaticos.stream().skip(manter).forEach(BackupService::apagarSilencioso);
    }

    /** O horário mais recente que já passou (hoje ou ontem) ainda não tem backup automático. */
    private static boolean pendente(BackupEntity config, ZonedDateTime agora) {
        ZonedDateTime horarioDeHoje = agora.with(LocalTime.parse(config.getHorario())).truncatedTo(ChronoUnit.MINUTES);
        ZonedDateTime ultimoHorario = agora.isBefore(horarioDeHoje) ? horarioDeHoje.minusDays(1) : horarioDeHoje;
        return config.getUltimoAutomaticoEm() == null || config.getUltimoAutomaticoEm().toInstant().isBefore(ultimoHorario.toInstant());
    }

    private BackupConfigResponse resposta(BackupEntity config) {
        Path pasta = pasta(config);
        Path ferramentas = postgres.pasta();
        return new BackupConfigResponse(pasta.toString(), config.getPasta() == null, config.getAutomatico(), config.getHorario(),
            config.getManter(), config.getSenha() != null,
            config.getUltimoAutomaticoEm() == null ? null : config.getUltimoAutomaticoEm().toInstant(),
            config.getUltimaSituacao(), config.getUltimaMensagem(), proximo(config),
            ferramentas == null ? null : ferramentas.toString());
    }

    private Instant proximo(BackupEntity config) {
        if (!config.getAutomatico()) return null;
        ZonedDateTime agora = ZonedDateTime.now(FUSO);
        if (pendente(config, agora)) {
            Instant tentativa = proximaTentativa.isAfter(Instant.now()) ? proximaTentativa : agora.plusMinutes(1).toInstant();
            return tentativa.truncatedTo(ChronoUnit.MINUTES);
        }
        ZonedDateTime horarioDeHoje = agora.with(LocalTime.parse(config.getHorario())).truncatedTo(ChronoUnit.MINUTES);
        return (agora.isBefore(horarioDeHoje) ? horarioDeHoje : horarioDeHoje.plusDays(1)).toInstant();
    }

    private static Path pasta(BackupEntity config) {
        return config.getPasta() != null ? Path.of(config.getPasta()) : pastaPadrao();
    }

    /** Dentro do OneDrive, se o computador tiver (assim os arquivos vão também para a nuvem); senão, na pasta do usuário. */
    static Path pastaPadrao() {
        Path casa = Path.of(System.getProperty("user.home"));
        try (Stream<Path> itens = Files.list(casa)) {
            return itens.filter(Files::isDirectory).filter(p -> p.getFileName().toString().startsWith("OneDrive"))
                .sorted().findFirst().orElse(casa).resolve(PASTA_PADRAO);
        } catch (IOException | RuntimeException e) {
            return casa.resolve(PASTA_PADRAO);
        }
    }

    private static void conferirPasta(String texto) {
        Path pasta;
        try {
            pasta = Path.of(texto);
        } catch (RuntimeException e) {
            throw new ApiException("O caminho da pasta é inválido.");
        }
        if (!pasta.isAbsolute()) throw new ApiException("Informe o caminho completo da pasta (ex.: D:\\Backups).");
        try {
            Files.createDirectories(pasta);
            Path teste = Files.createTempFile(pasta, ".teste-", ".tmp");
            Files.delete(teste);
        } catch (IOException | RuntimeException e) {
            throw new ApiException("Não foi possível salvar arquivos nesta pasta. Confira o caminho e se o disco está conectado.");
        }
    }

    private static List<BackupArquivoResponse> arquivos(Path pasta) {
        return listarArquivos(pasta).stream().map(BackupService::descrever).toList();
    }

    /** Arquivos de backup da pasta, do mais novo para o mais antigo (o nome começa com a data e a hora). */
    private static List<Path> listarArquivos(Path pasta) {
        if (!Files.isDirectory(pasta)) return List.of();
        try (Stream<Path> itens = Files.list(pasta)) {
            return itens.filter(p -> NOME.matcher(p.getFileName().toString()).matches() && Files.isRegularFile(p))
                .sorted(Comparator.comparing((Path p) -> ordem(p.getFileName().toString())).reversed()).toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    private static BackupArquivoResponse descrever(Path arquivo) {
        String nome = arquivo.getFileName().toString();
        try {
            return new BackupArquivoResponse(nome, Files.size(arquivo), criadoEm(nome), TIPOS.get(tipo(nome)),
                ArquivoProtegido.protegido(arquivo));
        } catch (IOException e) {
            return new BackupArquivoResponse(nome, 0, criadoEm(nome), TIPOS.get(tipo(nome)), false);
        }
    }

    private Path resolver(String nome) {
        if (nome == null || !NOME.matcher(nome).matches()) throw new ApiException("Backup não encontrado.", 404);
        return pasta(repository.configuracao()).resolve(nome);
    }

    private static Path novoArquivo(Path pasta, String tipo) {
        String carimbo = LocalDateTime.now(FUSO).format(CARIMBO);
        Path arquivo = pasta.resolve("farmacia-sao-luis_" + carimbo + "_" + tipo + ".backup");
        for (int i = 1; Files.exists(arquivo); i++) {
            arquivo = pasta.resolve("farmacia-sao-luis_" + carimbo + "-" + i + "_" + tipo + ".backup");
        }
        return arquivo;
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
        return m.matches() ? LocalDateTime.parse(m.group(1), CARIMBO).atZone(FUSO).toInstant() : null;
    }

    private static String quando(Path arquivo) {
        Instant criado = criadoEm(arquivo.getFileName().toString());
        return criado == null ? arquivo.getFileName().toString() : criado.atZone(FUSO).format(DATA_HORA);
    }

    private <T> T comTrava(Supplier<T> tarefa) {
        if (!emAndamento.tryLock()) {
            throw new ApiException("Já existe um backup ou uma restauração em andamento. Aguarde terminar e tente de novo.", 409);
        }
        try {
            return tarefa.get();
        } finally {
            emAndamento.unlock();
        }
    }

    private static boolean comeca(byte[] conteudo, byte[] inicio) {
        return conteudo.length >= inicio.length && Arrays.equals(Arrays.copyOf(conteudo, inicio.length), inicio);
    }

    private static void apagarTemporario(Path temporario, Path original) {
        if (temporario != null && !temporario.equals(original)) apagarSilencioso(temporario);
    }

    private static void apagarSilencioso(Path arquivo) {
        try {
            Files.deleteIfExists(arquivo);
        } catch (IOException e) {
            log.warn("Não foi possível apagar {}: {}", arquivo, e.getMessage());
        }
    }
}
