package br.com.farmaciasaoluis.configuracoes.backup;

import java.io.IOException;
import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import br.com.farmaciasaoluis.auditoria.AuditoriaService;
import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.erro.FalhaInternaException;
import br.com.farmaciasaoluis.comum.operador.Operador;
import br.com.farmaciasaoluis.comum.web.MensagemResponse;
import br.com.farmaciasaoluis.config.Migracoes;
import br.com.farmaciasaoluis.configuracoes.backup.dto.RestauracaoRequest;

/**
 * Restaurar um backup: troca TODOS os dados do banco pelos do arquivo. Antes, o sistema sempre faz um backup dos dados
 * atuais ("antes de restaurar") e, se a restauração falhar, devolve esses dados.
 */
@Service
class RestauracaoService {

    private static final Logger log = LoggerFactory.getLogger(RestauracaoService.class);

    private final BackupRepository repository;
    private final CopiaDoBanco copia;
    private final FerramentasDoPostgres postgres;
    private final Migracoes migracoes;
    private final AuditoriaService auditoria;
    private final Operador operador;

    RestauracaoService(BackupRepository repository, CopiaDoBanco copia, FerramentasDoPostgres postgres, Migracoes migracoes,
                       AuditoriaService auditoria, Operador operador) {
        this.repository = repository;
        this.copia = copia;
        this.postgres = postgres;
        this.migracoes = migracoes;
        this.auditoria = auditoria;
        this.operador = operador;
    }

    MensagemResponse restaurar(String nome, RestauracaoRequest dados) {
        BackupEntity config = repository.configuracao().copia();
        Path origem = PastaDeBackups.de(config).arquivo(nome);
        String senha = dados.password() != null && !dados.password().isEmpty() ? dados.password() : config.getSenha();
        return copia.comTrava(() -> restaurar(origem, senha, config));
    }

    private MensagemResponse restaurar(Path origem, String senha, BackupEntity config) {
        Path aberto = null;
        Path seguranca = null;
        Path segurancaAberta = null;
        try {
            aberto = copia.abrir(origem, senha);
            seguranca = copia.gerar(config, PastaDeBackups.ANTES_DE_RESTAURAR);
            segurancaAberta = copia.abrir(seguranca, config.getSenha());
            trocarOsDados(aberto, segurancaAberta, seguranca, config);
            // Busca o operador de novo: os usuários agora são os do backup.
            auditoria.registrar(operador.usuarioId(), "restore", "backup", origem.getFileName().toString());
            return new MensagemResponse("Backup de " + PastaDeBackups.quando(origem) + " restaurado. Os dados que estavam no sistema foram "
                + "salvos antes, no backup \u201CAntes de restaurar\u201D de " + PastaDeBackups.quando(seguranca) + ".");
        } finally {
            copia.fechar(aberto, origem);
            copia.fechar(segurancaAberta, seguranca);
        }
    }

    private void trocarOsDados(Path aberto, Path segurancaAberta, Path seguranca, BackupEntity config) {
        try {
            importar(aberto);
        } catch (IOException | RuntimeException falha) {
            log.warn("A restauração falhou: devolvendo os dados anteriores", falha);
            voltar(segurancaAberta, seguranca);
            prepararOsDados(config);
            throw new ApiException("Não foi possível restaurar este backup. Os dados anteriores foram mantidos. " + falha.getMessage());
        }
        prepararOsDados(config);
    }

    private void voltar(Path segurancaAberta, Path seguranca) {
        try {
            importar(segurancaAberta);
        } catch (IOException | RuntimeException e) {
            throw new FalhaInternaException("A restauração falhou e não foi possível voltar os dados anteriores automaticamente. "
                + "Eles estão salvos no backup " + seguranca.getFileName() + ": restaure-o antes de continuar usando o sistema.", e);
        }
    }

    private void importar(Path arquivo) throws IOException {
        migracoes.apagarTudo();
        postgres.importar(arquivo);
    }

    /** Depois de trocar os dados: conexões novas, migrações em dia e a configuração do backup deste computador de volta. */
    private void prepararOsDados(BackupEntity guardada) {
        postgres.renovarConexoes();
        migracoes.aplicar();
        BackupEntity config = repository.findById(BackupEntity.ID).orElseGet(BackupEntity::new);
        config.copiarDe(guardada);
        repository.saveAndFlush(config);
    }
}
