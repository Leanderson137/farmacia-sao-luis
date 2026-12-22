package br.com.farmaciasaoluis.estoque.validade;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.farmaciasaoluis.estoque.validade.dto.AlertaFiltro;
import br.com.farmaciasaoluis.estoque.validade.dto.AlertaResponse;

/** Alertas de validade: a rotina atualiza a situação dos lotes e cria um alerta por lote e nível. */
@Service
public class AlertaService {

    private static final Logger log = LoggerFactory.getLogger(AlertaService.class);

    private final AlertaRepository repository;
    private final TransactionTemplate transacao;

    AlertaService(AlertaRepository repository, TransactionTemplate transacao) {
        this.transacao = transacao;
        this.repository = repository;
    }

    /** Resultado da verificação: lotes que mudaram de situação e alertas novos. */
    public record Verificacao(int lotesAtualizados, int alertasNovos) {
    }

    /** Atualiza a situação de validade dos lotes e cria alertas. Ignora lotes zerados ou descartados. */
    @Transactional
    public Verificacao verificarValidades() {
        int atualizados = repository.atualizarSituacaoDosLotes();
        int alertas = repository.criarAlertas();
        return new Verificacao(atualizados, alertas);
    }

    /** Roda ao ligar o servidor e todo dia às 8h. */
    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(cron = "0 0 8 * * *", zone = "America/Fortaleza")
    public void rotinaDiaria() {
        if (System.getProperty("tarefa") != null) return;
        try {
            Verificacao resultado = transacao.execute(estado -> verificarValidades());
            log.info("Validades verificadas: {} lote(s) atualizado(s), {} alerta(s) novo(s).", resultado.lotesAtualizados(), resultado.alertasNovos());
        } catch (RuntimeException erro) {
            log.error("Erro na verificação de validades", erro);
        }
    }

    @Transactional(readOnly = true)
    List<AlertaResponse> listar(AlertaFiltro filtro) {
        String visto = filtro.seen() == null ? null : String.valueOf("true".equals(filtro.seen()));
        return repository.listar(visto, filtro.level());
    }

    @Transactional
    void marcarTodosComoVistos() {
        repository.marcarTodosComoVistos();
    }
}
