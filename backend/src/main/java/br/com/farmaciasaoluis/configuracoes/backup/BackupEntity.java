package br.com.farmaciasaoluis.configuracoes.backup;

import java.time.OffsetDateTime;

import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Configuração do backup do banco (uma única linha, id = 1): pasta, horário, quantos manter e senha (tabela backup_settings). */
@Entity
@Table(name = "backup_settings")
@Getter
@Setter
public class BackupEntity {

    /** A tabela tem uma única linha. */
    public static final short ID = 1;

    @Id
    @Column(name = "id", nullable = false)
    private Short id = ID;

    /** Pasta onde os arquivos são salvos; null = pasta padrão. */
    @Column(name = "folder")
    private String pasta;

    @Column(name = "automatic", nullable = false)
    private Boolean automatico = true;

    /** Horário do backup automático (HH:mm). */
    @Column(name = "daily_time", nullable = false)
    private String horario = "12:00";

    /** Quantos backups automáticos manter; os mais antigos são apagados. */
    @Column(name = "keep_count", nullable = false)
    private Integer manter = 30;

    /** Senha que protege os arquivos; null = arquivos sem senha. */
    @Column(name = "password")
    private String senha;

    @Column(name = "last_automatic_at")
    private OffsetDateTime ultimoAutomaticoEm;

    /** Resultado do último backup automático: ok ou error. */
    @Column(name = "last_status")
    private String ultimaSituacao;

    @Column(name = "last_message")
    private String ultimaMensagem;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime atualizadoEm;

    /** Cópia da configuração, para devolver depois de uma restauração (a configuração é deste computador, não dos dados). */
    BackupEntity copia() {
        BackupEntity copia = new BackupEntity();
        copia.copiarDe(this);
        return copia;
    }

    /** Fica com a configuração e o último resultado de outra (depois de restaurar, a deste computador volta). */
    void copiarDe(BackupEntity outra) {
        pasta = outra.pasta;
        automatico = outra.automatico;
        horario = outra.horario;
        manter = outra.manter;
        senha = outra.senha;
        ultimoAutomaticoEm = outra.ultimoAutomaticoEm;
        ultimaSituacao = outra.ultimaSituacao;
        ultimaMensagem = outra.ultimaMensagem;
    }
}
