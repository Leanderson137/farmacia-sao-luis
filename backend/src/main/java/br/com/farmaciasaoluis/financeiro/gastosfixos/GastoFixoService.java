package br.com.farmaciasaoluis.financeiro.gastosfixos;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.farmaciasaoluis.auditoria.AuditoriaService;
import br.com.farmaciasaoluis.comum.erro.NaoEncontradoException;
import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.financeiro.gastosfixos.dto.AtivacaoRequest;
import br.com.farmaciasaoluis.financeiro.gastosfixos.dto.GastoFixoRequest;
import br.com.farmaciasaoluis.financeiro.gastosfixos.dto.GastoFixoResponse;
import br.com.farmaciasaoluis.financeiro.gastosfixos.dto.GastoFixoSalvoResponse;
import br.com.farmaciasaoluis.financeiro.gastosfixos.dto.GastosFixosResponse;
import tools.jackson.databind.json.JsonMapper;

/**
 * Gastos fixos: despesas que se repetem todo mês (aluguel, luz, água, internet, salários, contador...).
 *
 * <p>Cada gasto fixo gera sozinho a conta a pagar do mês atual e do próximo, uma única vez por mês
 * (índice único por gasto + mês). Assim o fluxo de caixa já enxerga o mês seguinte.
 * Gastos de valor variável (luz, água) nascem com o valor estimado, marcados como "estimado",
 * e o valor é confirmado quando a fatura chega (em Contas a pagar).
 *
 * <p>Público porque Contas a pagar e Fluxo de caixa pedem a geração antes de listar.
 */
@Service
public class GastoFixoService {

    private static final Logger log = LoggerFactory.getLogger(GastoFixoService.class);
    private static final String[] MESES = {"jan", "fev", "mar", "abr", "mai", "jun", "jul", "ago", "set", "out", "nov", "dez"};

    private final GastoFixoRepository repository;
    private final AuditoriaService auditoria;
    private final JsonMapper json;
    private final TransactionTemplate transacao;

    GastoFixoService(GastoFixoRepository repository, AuditoriaService auditoria, JsonMapper json, TransactionTemplate transacao) {
        this.transacao = transacao;
        this.repository = repository;
        this.auditoria = auditoria;
        this.json = json;
    }

    /** Primeiro dia do mês da data, deslocado em N meses. */
    static LocalDate inicioDoMes(String iso, int meses) {
        return YearMonth.parse(iso.substring(0, 7)).plusMonths(meses).atDay(1);
    }

    /** Dia do vencimento dentro do mês (dia 31 vira o último dia em meses menores). */
    static LocalDate vencimentoNoMes(LocalDate mes, int dia) {
        YearMonth ym = YearMonth.from(mes);
        return ym.atDay(Math.min(dia, ym.lengthOfMonth()));
    }

    static String nomeDoMes(LocalDate mes) {
        return MESES[mes.getMonthValue() - 1] + "/" + mes.getYear();
    }

    /** Gera as contas do mês atual e do próximo para os gastos fixos ativos. Pode rodar quantas vezes quiser. */
    @Transactional
    public int gerarContas() {
        LocalDate atual = inicioDoMes(Datas.hoje(), 0);
        List<LocalDate> meses = List.of(atual, atual.plusMonths(1));
        int criadas = 0;
        for (GastoFixoEntity gasto : repository.findByAtivoTrue()) {
            for (LocalDate mes : meses) {
                if (mes.isBefore(inicioDoMes(gasto.getInicio().toString(), 0))) continue;
                if (gasto.getFim() != null && mes.isAfter(inicioDoMes(gasto.getFim().toString(), 0))) continue;
                criadas += repository.gerarContaDoMes(gasto.getDescricao() + " — " + nomeDoMes(mes),
                    gasto.getFornecedorId() == null ? null : gasto.getFornecedorId().toString(), gasto.getCategoriaId(),
                    vencimentoNoMes(mes, gasto.getDiaDoVencimento()), gasto.getValor(), gasto.getId(), gasto.getValorVariavel(),
                    gasto.getCriadoPor());
            }
        }
        return criadas;
    }

    /**
     * Cria as contas do mês atual e do próximo assim que o sistema sobe e depois a cada 6 horas.
     * Não roda nas tarefas de manutenção (zerar dados, estoque de teste...).
     */
    @EventListener(ApplicationReadyEvent.class)
    @Scheduled(initialDelay = 6 * 60 * 60 * 1000L, fixedRate = 6 * 60 * 60 * 1000L)
    public void rotina() {
        if (System.getProperty("tarefa") != null) return;
        try {
            transacao.executeWithoutResult(estado -> gerarContas());
        } catch (RuntimeException erro) {
            log.error("Não foi possível gerar as contas dos gastos fixos", erro);
        }
    }

    @Transactional
    GastosFixosResponse listar() {
        gerarContas();
        List<GastoFixoResponse> itens = repository.listar();
        BigDecimal totalMensal = BigDecimal.ZERO;
        BigDecimal emAbertoNoMes = BigDecimal.ZERO;
        int pagosNoMes = 0;
        int ativos = 0;
        for (GastoFixoResponse item : itens) {
            if (!Boolean.TRUE.equals(item.active())) continue;
            ativos++;
            totalMensal = totalMensal.add(item.amount());
            if ("paid".equals(item.currentStatus())) pagosNoMes++;
            if ("open".equals(item.currentStatus()) || "partial".equals(item.currentStatus())) emAbertoNoMes = emAbertoNoMes.add(item.currentAmount());
        }
        return new GastosFixosResponse(itens, new GastosFixosResponse.Resumo(totalMensal, ativos, pagosNoMes, emAbertoNoMes));
    }

    @Transactional
    GastoFixoSalvoResponse cadastrar(GastoFixoRequest dados, UUID usuarioId) {
        GastoFixoEntity gasto = new GastoFixoEntity();
        aplicar(dados, gasto);
        gasto.setCriadoPor(usuarioId);
        String id = repository.saveAndFlush(gasto).getId().toString();
        auditoria.registrar(usuarioId, "create", "recurring_expense", id, null, valores(dados));
        gerarContas();
        return new GastoFixoSalvoResponse(id, null);
    }

    /** Altera o gasto e leva valor, dia, categoria e fornecedor novos para as contas futuras ainda não pagas. */
    @Transactional
    GastoFixoSalvoResponse alterar(String id, GastoFixoRequest dados, UUID usuarioId) {
        GastoFixoEntity gasto = repository.buscarParaAlterar(UUID.fromString(id)).orElseThrow(() -> new NaoEncontradoException("Gasto fixo não encontrado."));
        Object antes = json.readTree(repository.comoJson(gasto.getId()));
        aplicar(dados, gasto);
        repository.saveAndFlush(gasto);
        repository.atualizarCategoriaDasContasFuturas(gasto.getId(), gasto.getCategoriaId(), dados.supplierId());
        for (GastoFixoRepository.ContaFutura conta : repository.contasFuturasEmAberto(gasto.getId())) {
            repository.atualizarContaFutura(conta.id(), gasto.getValor(), vencimentoNoMes(inicioDoMes(conta.competence(), 0), dados.dueDay()),
                dados.variableAmount());
        }
        auditoria.registrar(usuarioId, "update", "recurring_expense", id, antes, valores(dados));
        gerarContas();
        return new GastoFixoSalvoResponse(id, null);
    }

    /** Pausar: para de gerar contas novas e cancela as futuras que ainda não foram pagas. Retomar volta a gerar. */
    @Transactional
    GastoFixoSalvoResponse ativar(String id, AtivacaoRequest dados, UUID usuarioId) {
        boolean ativo = Boolean.TRUE.equals(dados.active());
        GastoFixoEntity gasto = repository.buscarParaAlterar(UUID.fromString(id)).orElseThrow(() -> new NaoEncontradoException("Gasto fixo não encontrado."));
        gasto.setAtivo(ativo);
        repository.saveAndFlush(gasto);
        if (!ativo) {
            repository.cancelarContasFuturas(gasto.getId());
        } else {
            // Ao retomar, as contas canceladas pela pausa voltam a ficar em aberto (com o valor que já tinham)
            // e os meses que faltarem são gerados de novo.
            repository.reabrirContasCanceladasPelaPausa(gasto.getId());
            gerarContas();
        }
        auditoria.registrar(usuarioId, ativo ? "resume" : "pause", "recurring_expense", id, null, Map.of("active", ativo));
        return new GastoFixoSalvoResponse(id, ativo);
    }

    /** Excluir: some da lista; as contas já pagas continuam no histórico e as futuras em aberto são removidas. */
    @Transactional
    GastoFixoSalvoResponse excluir(String id, UUID usuarioId) {
        GastoFixoEntity gasto = repository.buscarParaAlterar(UUID.fromString(id)).orElseThrow(() -> new NaoEncontradoException("Gasto fixo não encontrado."));
        Object antes = json.readTree(repository.comoJson(gasto.getId()));
        repository.removerContasFuturas(gasto.getId());
        repository.delete(gasto);
        repository.flush();
        auditoria.registrar(usuarioId, "delete", "recurring_expense", id, antes, null);
        return new GastoFixoSalvoResponse(id, null);
    }

    private static void aplicar(GastoFixoRequest d, GastoFixoEntity g) {
        g.setDescricao(d.description());
        g.setCategoriaId(UUID.fromString(d.chartAccountId()));
        g.setFornecedorId(d.supplierId() == null ? null : UUID.fromString(d.supplierId()));
        g.setValor(d.amount());
        g.setDiaDoVencimento(d.dueDay().shortValue());
        g.setValorVariavel(d.variableAmount());
        g.setInicio(inicioDoMes(inicio(d), 0));
        g.setFim(d.endsOn() == null ? null : inicioDoMes(d.endsOn(), 0));
        g.setObservacao(d.notes());
    }

    private static String inicio(GastoFixoRequest d) {
        return d.startsOn() != null ? d.startsOn() : inicioDoMes(Datas.hoje(), 0).toString();
    }

    /** Os dados como ficam na auditoria. */
    private static Map<String, Object> valores(GastoFixoRequest d) {
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("description", d.description());
        v.put("chartAccountId", d.chartAccountId());
        v.put("supplierId", d.supplierId());
        v.put("amount", d.amount());
        v.put("dueDay", d.dueDay());
        v.put("variableAmount", d.variableAmount());
        v.put("startsOn", inicio(d));
        v.put("endsOn", d.endsOn());
        v.put("notes", d.notes());
        return v;
    }
}
