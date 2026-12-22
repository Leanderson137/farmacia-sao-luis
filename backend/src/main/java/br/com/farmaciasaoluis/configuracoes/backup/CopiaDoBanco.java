package br.com.farmaciasaoluis.configuracoes.backup;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

import org.springframework.stereotype.Component;

import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.erro.ConflitoException;
import br.com.farmaciasaoluis.comum.erro.FalhaInternaException;

/**
 * Gera e abre os arquivos de backup: o pg_dump faz a cópia do banco e, se houver senha, o {@link ArquivoProtegido} a cifra.
 * Guarda também a trava que deixa só um backup ou restauração rodar por vez.
 */
@Component
class CopiaDoBanco {

    private static final byte[] ASSINATURA_PG_DUMP = "PGDMP".getBytes(StandardCharsets.US_ASCII);

    private final FerramentasDoPostgres postgres;
    private final ReentrantLock emAndamento = new ReentrantLock();

    CopiaDoBanco(FerramentasDoPostgres postgres) {
        this.postgres = postgres;
    }

    /** Roda a tarefa se nenhuma outra estiver em andamento; senão, recusa. */
    <T> T comTrava(Supplier<T> tarefa) {
        if (!emAndamento.tryLock()) {
            throw new ConflitoException("Já existe um backup ou uma restauração em andamento. Aguarde terminar e tente de novo.");
        }
        try {
            return tarefa.get();
        } finally {
            emAndamento.unlock();
        }
    }

    /** Gera um backup na pasta configurada (com senha, se houver). Chamar só dentro de comTrava. */
    Path gerar(BackupEntity config, String tipo) {
        Path parcial = null;
        Path cifrado = null;
        try {
            Path destino = PastaDeBackups.de(config).novo(tipo);
            parcial = destino.resolveSibling(destino.getFileName() + ".parcial");
            cifrado = destino.resolveSibling(destino.getFileName() + ".cifrando");
            postgres.exportar(parcial);
            // O arquivo só ganha o nome final quando está completo: um backup pela metade nunca aparece na lista.
            if (config.getSenha() != null) {
                ArquivoProtegido.proteger(parcial, cifrado, config.getSenha());
                Files.move(cifrado, destino, StandardCopyOption.ATOMIC_MOVE);
            } else {
                Files.move(parcial, destino, StandardCopyOption.ATOMIC_MOVE);
            }
            return destino;
        } catch (IOException e) {
            throw new FalhaInternaException("Não foi possível gerar o backup. " + e.getMessage(), e);
        } finally {
            if (parcial != null) PastaDeBackups.apagarSeExistir(parcial);
            if (cifrado != null) PastaDeBackups.apagarSeExistir(cifrado);
        }
    }

    /** O arquivo pronto para o pg_restore: o próprio, ou uma cópia aberta com a senha (apagar depois com {@link #fechar}). */
    Path abrir(Path arquivo, String senha) {
        Path pronto = arquivo;
        try {
            if (ArquivoProtegido.protegido(arquivo)) {
                if (senha == null || senha.isEmpty()) {
                    throw new ApiException("Este backup é protegido por senha. Informe a senha usada quando ele foi feito.");
                }
                pronto = arquivo.resolveSibling(arquivo.getFileName() + ".abrindo");
                ArquivoProtegido.abrir(arquivo, pronto, senha);
            }
            if (!doPgDump(comeco(pronto))) throw new ApiException("Este arquivo não é um backup válido.");
            return pronto;
        } catch (ArquivoProtegido.SenhaIncorreta e) {
            fechar(pronto, arquivo);
            throw new ApiException(e.getMessage());
        } catch (IOException e) {
            fechar(pronto, arquivo);
            throw new FalhaInternaException("Não foi possível ler o backup: " + e.getMessage(), e);
        } catch (ApiException e) {
            fechar(pronto, arquivo);
            throw e;
        }
    }

    /** Apaga a cópia aberta com a senha. O arquivo original nunca é apagado. */
    void fechar(Path aberto, Path original) {
        if (aberto != null && !aberto.equals(original)) PastaDeBackups.apagarSeExistir(aberto);
    }

    /** Se o conteúdo tem cara de backup deste sistema: o arquivo do pg_dump, protegido com senha ou não. */
    static boolean reconhece(byte[] conteudo) {
        return doPgDump(conteudo) || ArquivoProtegido.protegido(conteudo);
    }

    private static boolean doPgDump(byte[] conteudo) {
        return conteudo.length >= ASSINATURA_PG_DUMP.length
            && Arrays.equals(Arrays.copyOf(conteudo, ASSINATURA_PG_DUMP.length), ASSINATURA_PG_DUMP);
    }

    private static byte[] comeco(Path arquivo) throws IOException {
        try (InputStream entrada = Files.newInputStream(arquivo)) {
            return entrada.readNBytes(ASSINATURA_PG_DUMP.length);
        }
    }
}
