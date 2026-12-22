package br.com.farmaciasaoluis.configuracoes.backup;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Random;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Proteção dos backups com senha: abre só com a senha certa e recusa arquivo cortado. */
class ArquivoProtegidoTest {

    @TempDir
    Path pasta;

    @Test
    void abreComASenhaCertaEDevolveOMesmoConteudo() throws Exception {
        // 2,5 MB: mais de um bloco de 1 MB
        byte[] conteudo = new byte[2_500_000];
        new Random(42).nextBytes(conteudo);
        Path original = Files.write(pasta.resolve("original"), conteudo);
        Path protegido = pasta.resolve("protegido");
        Path aberto = pasta.resolve("aberto");

        ArquivoProtegido.proteger(original, protegido, "segredo123");
        assertTrue(ArquivoProtegido.protegido(protegido));
        assertFalse(ArquivoProtegido.protegido(original));

        ArquivoProtegido.abrir(protegido, aberto, "segredo123");
        assertArrayEquals(conteudo, Files.readAllBytes(aberto));
    }

    @Test
    void recusaSenhaErrada() throws Exception {
        Path original = Files.writeString(pasta.resolve("original"), "dados da farmácia");
        Path protegido = pasta.resolve("protegido");
        ArquivoProtegido.proteger(original, protegido, "segredo123");

        assertThrows(ArquivoProtegido.SenhaIncorreta.class,
            () -> ArquivoProtegido.abrir(protegido, pasta.resolve("aberto"), "outra-senha"));
    }

    @Test
    void recusaArquivoCortado() throws Exception {
        byte[] conteudo = new byte[1_500_000];
        new Random(7).nextBytes(conteudo);
        Path original = Files.write(pasta.resolve("original"), conteudo);
        Path protegido = pasta.resolve("protegido");
        ArquivoProtegido.proteger(original, protegido, "segredo123");

        byte[] inteiro = Files.readAllBytes(protegido);
        Path cortado = Files.write(pasta.resolve("cortado"), Arrays.copyOf(inteiro, inteiro.length - 600_000));
        assertThrows(ArquivoProtegido.SenhaIncorreta.class,
            () -> ArquivoProtegido.abrir(cortado, pasta.resolve("aberto"), "segredo123"));
    }

    @Test
    void arquivoVazioTambemFunciona() throws Exception {
        Path original = Files.write(pasta.resolve("original"), new byte[0]);
        Path protegido = pasta.resolve("protegido");
        Path aberto = pasta.resolve("aberto");
        ArquivoProtegido.proteger(original, protegido, "segredo123");
        ArquivoProtegido.abrir(protegido, aberto, "segredo123");
        assertArrayEquals(new byte[0], Files.readAllBytes(aberto));
    }
}
