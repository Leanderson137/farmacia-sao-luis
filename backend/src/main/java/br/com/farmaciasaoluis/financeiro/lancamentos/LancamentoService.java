package br.com.farmaciasaoluis.financeiro.lancamentos;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.auditoria.AuditoriaService;
import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.erro.FalhaInternaException;
import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.financeiro.lancamentos.dto.LancamentoCriadoResponse;
import br.com.farmaciasaoluis.financeiro.lancamentos.dto.LancamentoFiltro;
import br.com.farmaciasaoluis.financeiro.lancamentos.dto.LancamentoRequest;
import br.com.farmaciasaoluis.financeiro.lancamentos.dto.LancamentoResponse;
import br.com.farmaciasaoluis.financeiro.planodecontas.PlanoDeContasRepository;

/**
 * Lançamentos: o extrato das contas, lançamentos avulsos e transferências entre contas.
 * novo() e salvar() são usados também por contas a pagar/receber e pela porta de entrada do financeiro (vendas).
 */
@Service
public class LancamentoService {

    private final LancamentoRepository repository;
    private final PlanoDeContasRepository planoDeContas;
    private final AuditoriaService auditoria;

    LancamentoService(LancamentoRepository repository, PlanoDeContasRepository planoDeContas, AuditoriaService auditoria) {
        this.repository = repository;
        this.planoDeContas = planoDeContas;
        this.auditoria = auditoria;
    }

    /** Meio-dia da data (yyyy-mm-dd): é assim que os lançamentos com data informada ficam gravados. */
    public static OffsetDateTime meioDia(String data) {
        return LocalDate.parse(data).atTime(LocalTime.NOON).atZone(Datas.FUSO).toOffsetDateTime();
    }

    /** Monta um lançamento já realizado (sem gravar: quem chama completa os vínculos e grava com salvar()). */
    public static LancamentoEntity novo(UUID contaId, String direcao, BigDecimal valor, OffsetDateTime ocorridoEm, UUID categoriaId,
                                      String descricao, UUID usuarioId) {
        LancamentoEntity lancamento = new LancamentoEntity();
        lancamento.setContaId(contaId);
        lancamento.setDirecao(direcao);
        lancamento.setValor(valor);
        lancamento.setOcorridoEm(ocorridoEm);
        lancamento.setCategoriaId(categoriaId);
        lancamento.setDescricao(descricao);
        lancamento.setCriadoPor(usuarioId);
        return lancamento;
    }

    /** Grava o lançamento montado por novo() (com os vínculos já preenchidos: conta a pagar, venda...). */
    @Transactional
    public LancamentoEntity salvar(LancamentoEntity lancamento) {
        return repository.saveAndFlush(lancamento);
    }

    @Transactional(readOnly = true)
    List<LancamentoResponse> listar(LancamentoFiltro filtro) {
        return repository.listar(filtro.accountId(), Datas.dia(filtro.start()), Datas.dia(filtro.end()));
    }

    /** Lançamento avulso (ex.: tarifa bancária, receita eventual) ou transferência entre contas. */
    @Transactional
    LancamentoCriadoResponse lancar(LancamentoRequest dados, UUID usuarioId) {
        OffsetDateTime quando = meioDia(dados.occurredAt() != null ? dados.occurredAt() : Datas.hoje());
        BigDecimal valor = dados.amount();
        UUID conta = UUID.fromString(dados.accountId());
        if ("transfer".equals(dados.kind())) {
            if (dados.targetAccountId() == null) throw new ApiException("Selecione a conta de destino.");
            if (dados.targetAccountId().equals(dados.accountId())) throw new ApiException("Escolha contas diferentes para a transferência.");
            UUID transferencia = planoDeContas.findByChaveDoSistema("transfer")
                .orElseThrow(() -> new FalhaInternaException("Conta do plano de contas \"transfer\" não encontrada.")).getId();
            UUID grupo = UUID.randomUUID();
            for (String[] lado : new String[][] {{dados.accountId(), "out"}, {dados.targetAccountId(), "in"}}) {
                LancamentoEntity parte = novo(UUID.fromString(lado[0]), lado[1], valor, quando, transferencia, dados.description(), usuarioId);
                parte.setGrupoDeTransferencia(grupo);
                repository.save(parte);
            }
            repository.flush();
            Map<String, Object> registro = new LinkedHashMap<>();
            registro.put("target", dados.targetAccountId());
            registro.put("amount", dados.amount());
            registro.put("description", dados.description());
            auditoria.registrar(usuarioId, "transfer", "financial_account", dados.accountId(), null, registro);
            return new LancamentoCriadoResponse(null, grupo.toString());
        }
        if (dados.chartAccountId() == null) throw new ApiException("Selecione a categoria (plano de contas).");
        LancamentoEntity lancamento = salvar(novo(conta, dados.kind(), valor, quando, UUID.fromString(dados.chartAccountId()),
            dados.description(), usuarioId));
        String id = lancamento.getId().toString();
        Map<String, Object> registro = new LinkedHashMap<>();
        registro.put("kind", dados.kind());
        registro.put("amount", dados.amount());
        registro.put("description", dados.description());
        auditoria.registrar(usuarioId, "create", "financial_transaction", id, null, registro);
        return new LancamentoCriadoResponse(id, null);
    }
}
