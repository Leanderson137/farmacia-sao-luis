package br.com.farmaciasaoluis.configuracoes.backup;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Protege um arquivo de backup com senha (AES-256-GCM, chave derivada da senha com PBKDF2).
 * O arquivo é cifrado em blocos de 1 MB, então backups grandes não precisam caber na memória;
 * o último bloco é marcado, o que impede que um arquivo cortado pela metade seja aceito.
 */
final class ArquivoProtegido {

    /** Início de todo arquivo protegido; é assim que o sistema reconhece que ele precisa de senha. */
    private static final byte[] ASSINATURA = "FSL-BACKUP-1\n".getBytes(StandardCharsets.US_ASCII);
    private static final int ITERACOES = 310_000;
    private static final int BLOCO = 1024 * 1024;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    /** Senha incorreta ou arquivo danificado. */
    static final class SenhaIncorreta extends Exception {
        SenhaIncorreta() {
            super("A senha não confere ou o arquivo está danificado.");
        }
    }

    private ArquivoProtegido() {
    }

    /** Se o arquivo foi protegido com senha (olha só o começo do arquivo). */
    static boolean protegido(Path arquivo) throws IOException {
        try (InputStream entrada = Files.newInputStream(arquivo)) {
            return Arrays.equals(entrada.readNBytes(ASSINATURA.length), ASSINATURA);
        }
    }

    /** O mesmo, para um arquivo que já está na memória. */
    static boolean protegido(byte[] conteudo) {
        return conteudo.length >= ASSINATURA.length && Arrays.equals(Arrays.copyOf(conteudo, ASSINATURA.length), ASSINATURA);
    }

    static void proteger(Path origem, Path destino, String senha) throws IOException {
        byte[] sal = aleatorio(16);
        byte[] prefixo = aleatorio(8);
        try (InputStream entrada = Files.newInputStream(origem);
             DataOutputStream saida = new DataOutputStream(Files.newOutputStream(destino))) {
            saida.write(ASSINATURA);
            saida.writeInt(ITERACOES);
            saida.write(sal);
            saida.write(prefixo);
            SecretKeySpec chave = chave(senha, sal, ITERACOES);
            byte[] atual = entrada.readNBytes(BLOCO);
            int numero = 0;
            while (true) {
                byte[] proximo = atual.length < BLOCO ? new byte[0] : entrada.readNBytes(BLOCO);
                boolean ultimo = proximo.length == 0;
                byte[] cifrado = cifra(Cipher.ENCRYPT_MODE, chave, prefixo, numero++, ultimo, atual);
                saida.writeBoolean(ultimo);
                saida.writeInt(cifrado.length);
                saida.write(cifrado);
                if (ultimo) break;
                atual = proximo;
            }
        } catch (GeneralSecurityException e) {
            throw new IOException("Não foi possível proteger o backup com senha.", e);
        }
    }

    static void abrir(Path origem, Path destino, String senha) throws IOException, SenhaIncorreta {
        try (DataInputStream entrada = new DataInputStream(Files.newInputStream(origem));
             OutputStream saida = Files.newOutputStream(destino)) {
            if (!Arrays.equals(entrada.readNBytes(ASSINATURA.length), ASSINATURA)) throw new SenhaIncorreta();
            int iteracoes = entrada.readInt();
            if (iteracoes < 100_000 || iteracoes > 10_000_000) throw new SenhaIncorreta();
            byte[] sal = entrada.readNBytes(16);
            byte[] prefixo = entrada.readNBytes(8);
            SecretKeySpec chave = chave(senha, sal, iteracoes);
            int numero = 0;
            boolean ultimo = false;
            while (!ultimo) {
                ultimo = entrada.readBoolean();
                int tamanho = entrada.readInt();
                if (tamanho < 16 || tamanho > BLOCO + 16) throw new SenhaIncorreta();
                saida.write(cifra(Cipher.DECRYPT_MODE, chave, prefixo, numero++, ultimo, entrada.readNBytes(tamanho)));
            }
        } catch (AEADBadTagException | EOFException e) {
            throw new SenhaIncorreta();
        } catch (GeneralSecurityException e) {
            throw new IOException("Não foi possível abrir o backup protegido.", e);
        }
    }

    private static byte[] cifra(int modo, SecretKeySpec chave, byte[] prefixo, int numero, boolean ultimo, byte[] dados)
        throws GeneralSecurityException {
        byte[] nonce = ByteBuffer.allocate(12).put(prefixo).putInt(numero).array();
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(modo, chave, new GCMParameterSpec(128, nonce));
        cipher.updateAAD(new byte[] {(byte) (ultimo ? 1 : 0)});
        return cipher.doFinal(dados);
    }

    private static SecretKeySpec chave(String senha, byte[] sal, int iteracoes) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(senha.toCharArray(), sal, iteracoes, 256);
        try {
            byte[] bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return new SecretKeySpec(bytes, "AES");
        } finally {
            spec.clearPassword();
        }
    }

    private static byte[] aleatorio(int tamanho) {
        byte[] bytes = new byte[tamanho];
        ALEATORIO.nextBytes(bytes);
        return bytes;
    }
}
