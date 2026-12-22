package br.com.farmaciasaoluis.configuracoes.backup;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;

import br.com.farmaciasaoluis.auditoria.AuditoriaService;
import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.erro.FalhaInternaException;
import br.com.farmaciasaoluis.comum.web.MensagemResponse;
import br.com.farmaciasaoluis.configuracoes.backup.dto.BackupArquivoResponse;
import br.com.farmaciasaoluis.configuracoes.backup.dto.BackupConfigRequest;
import br.com.farmaciasaoluis.configuracoes.backup.dto.BackupConfigResponse;
import br.com.farmaciasaoluis.configuracoes.backup.dto.BackupsResponse;

/**
 * Backup do banco: a configuração e os arquivos (fazer agora, listar, receber de outro computador e apagar).
 * O automático fica em {@link BackupAutomatico} e a restauração, em {@link RestauracaoService}.
 */
@Service
class BackupService {

    private final BackupRepository repository;
    private final CopiaDoBanco copia;
    private final BackupAutomatico automatico;
    private final FerramentasDoPostgres postgres;
    private final AuditoriaService auditoria;

    BackupService(BackupRepository repository, CopiaDoBanco copia, BackupAutomatico automatico, FerramentasDoPostgres postgres,
                  AuditoriaService auditoria) {
        this.repository = repository;
        this.copia = copia;
        this.automatico = automatico;
        this.postgres = postgres;
        this.auditoria = auditoria;
    }

    BackupsResponse listar() {
        BackupEntity config = repository.configuracao();
        return new BackupsResponse(resposta(config), PastaDeBackups.de(config).arquivos().stream().map(PastaDeBackups::descrever).toList());
    }

    BackupConfigResponse configurar(BackupConfigRequest d, UUID usuarioId) {
        BackupEntity config = repository.configuracao();
        String pasta = d.folder() == null || d.folder().isBlank() ? null : d.folder().strip();
        if (pasta != null) PastaDeBackups.conferir(pasta);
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
        Path arquivo = copia.comTrava(() -> copia.gerar(repository.configuracao(), PastaDeBackups.MANUAL));
        auditoria.registrar(usuarioId, "create", "backup", arquivo.getFileName().toString());
        return PastaDeBackups.descrever(arquivo);
    }

    Path arquivo(String nome) {
        return PastaDeBackups.de(repository.configuracao()).arquivo(nome);
    }

    MensagemResponse apagar(String nome, UUID usuarioId) {
        try {
            Files.delete(arquivo(nome));
        } catch (IOException e) {
            throw new FalhaInternaException("Não foi possível apagar o arquivo. Confira se ele não está aberto em outro programa.", e);
        }
        auditoria.registrar(usuarioId, "delete", "backup", nome);
        return new MensagemResponse("Backup apagado.");
    }

    /** Guarda na pasta um backup trazido de outro lugar (ex.: do computador antigo), para poder restaurá-lo. */
    BackupArquivoResponse receber(byte[] conteudo, UUID usuarioId) {
        if (conteudo == null || conteudo.length == 0) throw new ApiException("Selecione o arquivo do backup.");
        if (!CopiaDoBanco.reconhece(conteudo)) throw new ApiException("Este arquivo não é um backup da Farmácia São Luís.");
        Path destino;
        try {
            destino = PastaDeBackups.de(repository.configuracao()).novo(PastaDeBackups.ENVIADO);
            Files.write(destino, conteudo);
        } catch (IOException e) {
            throw new FalhaInternaException("Não foi possível guardar o arquivo na pasta de backups. Confira o espaço e se o disco está conectado.", e);
        }
        auditoria.registrar(usuarioId, "upload", "backup", destino.getFileName().toString());
        return PastaDeBackups.descrever(destino);
    }

    private BackupConfigResponse resposta(BackupEntity config) {
        Path ferramentas = postgres.pasta();
        return new BackupConfigResponse(PastaDeBackups.de(config).caminho().toString(), config.getPasta() == null, config.getAutomatico(),
            config.getHorario(), config.getManter(), config.getSenha() != null,
            config.getUltimoAutomaticoEm() == null ? null : config.getUltimoAutomaticoEm().toInstant(),
            config.getUltimaSituacao(), config.getUltimaMensagem(), automatico.proximo(config),
            ferramentas == null ? null : ferramentas.toString());
    }
}
