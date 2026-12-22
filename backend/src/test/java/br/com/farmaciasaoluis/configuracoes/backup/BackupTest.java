package br.com.farmaciasaoluis.configuracoes.backup;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import br.com.farmaciasaoluis.TesteDeApi;
import tools.jackson.databind.JsonNode;

/**
 * Backup de verdade (pg_dump e pg_restore) numa pasta temporária: gerar, proteger com senha, restaurar e apagar.
 * Se o computador não tiver o pg_dump, os testes são pulados.
 */
class BackupTest extends TesteDeApi {

    @DynamicPropertySource
    static void banco(DynamicPropertyRegistry registry) {
        bancoVazio(registry);
    }

    @TempDir
    Path pasta;

    @BeforeEach
    void pastaTemporaria() {
        assumeTrue(!ok(get("/backups")).get("settings").get("tools").isNull(), "pg_dump não encontrado neste computador");
        ok(put("/backups/settings", map("folder", pasta.toString(), "automatic", false, "dailyTime", "12:00", "keepCount", 5,
            "removePassword", true)));
    }

    private int clientes() {
        return ok(get("/customers/lookup/52998224725")).get("customer").isNull() ? 0 : 1;
    }

    @Test
    void restaurarVoltaOsDadosDoMomentoDoBackup() {
        JsonNode backup = ok(post("/backups", null), 201);
        assertThat(Files.exists(pasta.resolve(backup.get("name").asString()))).isTrue();
        ok(post("/customers", map("name", "Cliente depois do backup", "cpf", "529.982.247-25")), 201);
        assertThat(clientes()).isEqualTo(1);

        ok(post("/backups/" + backup.get("name").asString() + "/restore", map("confirmation", "RESTAURAR")));
        assertThat(clientes()).isZero();
        // a configuração do backup é deste computador: continua a mesma depois de restaurar
        assertThat(ok(get("/backups")).get("settings").get("folder").asString()).isEqualTo(pasta.toString());
        assertThat(any(ok(get("/backups")).get("files"), f -> f.get("kind").asString().equals("before_restore"))).isTrue();
    }

    @Test
    void backupComSenhaSoRestauraComASenhaCerta() {
        ok(put("/backups/settings", map("folder", pasta.toString(), "automatic", false, "dailyTime", "12:00", "keepCount", 5,
            "password", "segredo123")));
        JsonNode backup = ok(post("/backups", null), 201);
        assertThat(backup.get("isProtected").asBoolean()).isTrue();
        assertThat(erro(post("/backups/" + backup.get("name").asString() + "/restore",
            map("confirmation", "RESTAURAR", "password", "errada123")), 400)).isEqualTo("A senha não confere ou o arquivo está danificado.");
        ok(post("/backups/" + backup.get("name").asString() + "/restore", map("confirmation", "RESTAURAR")));
    }

    @Test
    void restaurarPedeConfirmacao() {
        JsonNode backup = ok(post("/backups", null), 201);
        assertThat(erro(post("/backups/" + backup.get("name").asString() + "/restore", map("confirmation", "sim")), 400))
            .isEqualTo("Digite RESTAURAR para confirmar.");
    }

    @Test
    void arquivoQueNaoEBackupERecusadoEApagarTiraDaPasta() {
        assertThat(erro(upload("/backups/upload", "não é backup".getBytes()), 400)).isEqualTo("Este arquivo não é um backup da Farmácia São Luís.");
        JsonNode backup = ok(post("/backups", null), 201);
        ok(delete("/backups/" + backup.get("name").asString()));
        assertThat(Files.exists(pasta.resolve(backup.get("name").asString()))).isFalse();
        assertThat(get("/backups/../segredo/file").status()).isIn(400, 404);
    }
}
