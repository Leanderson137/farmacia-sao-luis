package br.com.farmaciasaoluis.configuracoes.backup;

import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import br.com.farmaciasaoluis.comum.erro.ConflitoException;
import br.com.farmaciasaoluis.comum.util.Datas;

/**
 * O backup automático, uma vez por dia no horário configurado. Se o computador estiver desligado nesse horário,
 * roda assim que o sistema for ligado.
 */
@Component
class BackupAutomatico {

    private static final Logger log = LoggerFactory.getLogger(BackupAutomatico.class);

    private final BackupRepository repository;
    private final CopiaDoBanco copia;
    /** Depois de uma falha, espera uma hora antes de tentar de novo. */
    private volatile Instant proximaTentativa = Instant.EPOCH;

    BackupAutomatico(BackupRepository repository, CopiaDoBanco copia) {
        this.repository = repository;
        this.copia = copia;
    }

    /** Confere a cada minuto se já passou do horário e o backup ainda não foi feito. */
    @Scheduled(initialDelay = 60_000, fixedDelay = 60_000)
    void rotina() {
        if (System.getProperty("tarefa") != null) return;
        try {
            BackupEntity config = repository.configuracao();
            if (!config.getAutomatico() || !pendente(config, ZonedDateTime.now(Datas.FUSO)) || Instant.now().isBefore(proximaTentativa)) return;
            Path arquivo = copia.comTrava(() -> copia.gerar(config, PastaDeBackups.AUTOMATICO));
            PastaDeBackups.de(config).apagarAutomaticosAntigos(config.getManter());
            anotar(true, "Backup salvo: " + arquivo.getFileName());
            proximaTentativa = Instant.EPOCH;
            log.info("Backup automático salvo em {}", arquivo);
        } catch (ConflitoException ocupado) {
            log.info("Backup automático adiado por um minuto: já há um backup ou uma restauração em andamento");
        } catch (RuntimeException e) {
            proximaTentativa = Instant.now().plus(1, ChronoUnit.HOURS);
            log.warn("Backup automático falhou (nova tentativa em 1 hora)", e);
            anotarFalha(e.getMessage());
        }
    }

    /** Quando o próximo backup automático vai rodar; null se estiver desligado. */
    Instant proximo(BackupEntity config) {
        if (!config.getAutomatico()) return null;
        ZonedDateTime agora = ZonedDateTime.now(Datas.FUSO);
        if (pendente(config, agora)) {
            Instant tentativa = proximaTentativa.isAfter(Instant.now()) ? proximaTentativa : agora.plusMinutes(1).toInstant();
            return tentativa.truncatedTo(ChronoUnit.MINUTES);
        }
        ZonedDateTime horarioDeHoje = horarioDeHoje(config, agora);
        return (agora.isBefore(horarioDeHoje) ? horarioDeHoje : horarioDeHoje.plusDays(1)).toInstant();
    }

    /** O horário mais recente que já passou (hoje ou ontem) ainda não tem backup automático. */
    private static boolean pendente(BackupEntity config, ZonedDateTime agora) {
        ZonedDateTime horarioDeHoje = horarioDeHoje(config, agora);
        ZonedDateTime ultimoHorario = agora.isBefore(horarioDeHoje) ? horarioDeHoje.minusDays(1) : horarioDeHoje;
        return config.getUltimoAutomaticoEm() == null || config.getUltimoAutomaticoEm().toInstant().isBefore(ultimoHorario.toInstant());
    }

    private static ZonedDateTime horarioDeHoje(BackupEntity config, ZonedDateTime agora) {
        return agora.with(LocalTime.parse(config.getHorario())).truncatedTo(ChronoUnit.MINUTES);
    }

    private void anotar(boolean ok, String mensagem) {
        BackupEntity config = repository.configuracao();
        if (ok) config.setUltimoAutomaticoEm(OffsetDateTime.now(Datas.FUSO));
        config.setUltimaSituacao(ok ? "ok" : "error");
        config.setUltimaMensagem(mensagem);
        repository.saveAndFlush(config);
    }

    private void anotarFalha(String mensagem) {
        try {
            anotar(false, mensagem);
        } catch (RuntimeException e) {
            log.warn("Não foi possível anotar a falha do backup (o banco pode estar fora do ar): {}", e.getMessage());
        }
    }
}
