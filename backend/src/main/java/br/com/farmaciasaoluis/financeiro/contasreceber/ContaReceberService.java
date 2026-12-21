package br.com.farmaciasaoluis.financeiro.contasreceber;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.auditoria.AuditoriaService;
import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.comum.util.Numeros;
import br.com.farmaciasaoluis.comum.validacao.Formatos;
import br.com.farmaciasaoluis.financeiro.Financeiro;
import br.com.farmaciasaoluis.financeiro.contasreceber.dto.ContaReceberCriadaResponse;
import br.com.farmaciasaoluis.financeiro.contasreceber.dto.ContaReceberFiltro;
import br.com.farmaciasaoluis.financeiro.contasreceber.dto.ContaReceberRequest;
import br.com.farmaciasaoluis.financeiro.contasreceber.dto.ContaReceberResponse;
import br.com.farmaciasaoluis.financeiro.contasreceber.dto.ContaRecebidaResponse;
import br.com.farmaciasaoluis.financeiro.contasreceber.dto.RecebidasResponse;
import br.com.farmaciasaoluis.financeiro.contasreceber.dto.RecebimentoEmLoteRequest;
import br.com.farmaciasaoluis.financeiro.contasreceber.dto.RecebimentoRequest;
import br.com.farmaciasaoluis.financeiro.lancamentos.LancamentoEntity;
import br.com.farmaciasaoluis.financeiro.lancamentos.LancamentoService;

/**
 * Contas a receber: cadastro, recebimento (um a um ou em lote).
 * Os métodos públicos são usados pela porta de entrada do financeiro (vendas no Pix/cartão e estorno no cartão).
 */
@Service
public class ContaReceberService {

    private final ContaReceberRepository repository;
    private final LancamentoService lancamentos;
    private final AuditoriaService auditoria;

    ContaReceberService(ContaReceberRepository repository, LancamentoService lancamentos, AuditoriaService auditoria) {
        this.repository = repository;
        this.lancamentos = lancamentos;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    List<ContaReceberResponse> listar(ContaReceberFiltro filtro) {
        return repository.listar(filtro.status(), Datas.dia(filtro.start()), Datas.dia(filtro.end()), filtro.method());
    }

    @Transactional
    ContaReceberCriadaResponse cadastrar(ContaReceberRequest dados, UUID usuarioId) {
        ContaReceberEntity conta = new ContaReceberEntity();
        conta.setDescricao(dados.description());
        conta.setClienteId(dados.customerId() == null ? null : UUID.fromString(dados.customerId()));
        conta.setCategoriaId(UUID.fromString(dados.chartAccountId()));
        conta.setForma(dados.method());
        conta.setCompetencia(LocalDate.parse(dados.competenceDate() != null ? dados.competenceDate() : dados.dueDate()));
        conta.setVencimento(LocalDate.parse(dados.dueDate()));
        conta.setValorBruto(BigDecimal.valueOf(dados.amount()));
        conta.setTaxa(BigDecimal.ZERO);
        conta.setValor(BigDecimal.valueOf(dados.amount()));
        conta.setObservacao(dados.notes());
        conta.setCriadaPor(usuarioId);
        String id = repository.saveAndFlush(conta).getId().toString();
        Map<String, Object> registro = new LinkedHashMap<>();
        registro.put("description", dados.description());
        registro.put("amount", dados.amount());
        registro.put("dueDate", dados.dueDate());
        auditoria.registrar(usuarioId, "create", "receivable", id, null, registro);
        return new ContaReceberCriadaResponse(id);
    }

    /** Recebe a conta (total ou em parte) e lança a entrada na conta financeira escolhida. */
    @Transactional
    ContaRecebidaResponse receber(String id, RecebimentoRequest dados, UUID usuarioId) {
        String recebidoEm = dados.receivedAt() != null ? dados.receivedAt() : Datas.hojeUtc();
        ContaReceberEntity conta = repository.buscarParaAlterar(UUID.fromString(id))
            .orElseThrow(() -> new ApiException("Conta a receber não encontrada.", 404));
        if ("received".equals(conta.getStatus()) || "cancelled".equals(conta.getStatus())) {
            throw new ApiException("Esta conta já foi recebida ou cancelada.", 409);
        }
        long valorCentavos = Numeros.paraCentavos(conta.getValor().doubleValue());
        long emAberto = valorCentavos - Numeros.paraCentavos(conta.getValorRecebido().doubleValue());
        double valor = dados.amount() == null ? emAberto / 100.0 : dados.amount();
        if (Numeros.paraCentavos(valor) > emAberto) throw new ApiException("O valor recebido é maior que o saldo em aberto.");
        long recebidoCentavos = Numeros.paraCentavos(conta.getValorRecebido().doubleValue()) + Numeros.paraCentavos(valor);
        conta.setValorRecebido(new BigDecimal(Numeros.deCentavos(recebidoCentavos)));
        conta.setStatus(Financeiro.statusFor(valorCentavos, recebidoCentavos, "received"));
        repository.saveAndFlush(conta);
        LancamentoEntity entrada = LancamentoService.novo(UUID.fromString(dados.accountId()), "in", BigDecimal.valueOf(valor),
            LancamentoService.meioDia(recebidoEm), conta.getCategoriaId(), "Recebimento: " + conta.getDescricao(), usuarioId);
        entrada.setContaReceberId(conta.getId());
        lancamentos.salvar(entrada);
        Map<String, Object> registro = new LinkedHashMap<>();
        registro.put("amount", valor);
        registro.put("receivedAt", recebidoEm);
        registro.put("account", dados.accountId());
        auditoria.registrar(usuarioId, "receive", "receivable", id, null, registro);
        return new ContaRecebidaResponse(id, recebidoCentavos / 100.0);
    }

    /** Baixa em lote: recebe todas as contas escolhidas pelo saldo em aberto (ex.: repasse da maquininha). */
    @Transactional
    RecebidasResponse receberVarias(RecebimentoEmLoteRequest dados, UUID usuarioId) {
        if (dados.accountId() == null) throw new ApiException("Selecione a conta de entrada.");
        if (!dados.accountId().matches(Formatos.UUID)) throw new ApiException("A conta de entrada é inválido.");
        RecebimentoRequest recebimento = new RecebimentoRequest(dados.accountId(), dados.receivedAt(), null);
        for (String id : dados.ids()) receber(id, recebimento, usuarioId);
        return new RecebidasResponse(dados.ids().size());
    }

    // ------------------------------------------------------------------ usados pela porta de entrada (vendas)

    /** Grava uma conta a receber já montada (venda no Pix ou cartão). */
    @Transactional
    public void inserir(ContaReceberEntity conta) {
        repository.saveAndFlush(conta);
    }

    /**
     * Estorno no cartão: diminui as contas em aberto da venda (da última para a primeira), mantendo a taxa proporcional.
     * Conta que zera é cancelada.
     */
    @Transactional
    public void reduzirDaVenda(String vendaId, long centavos) {
        long resta = centavos;
        for (ContaReceberEntity conta : repository.emAbertoDaVenda(UUID.fromString(vendaId))) {
            if (resta <= 0) break;
            long bruto = Numeros.paraCentavos(conta.getValorBruto().doubleValue());
            long recebido = Numeros.paraCentavos(conta.getValorRecebido().doubleValue());
            long corte = Math.min(resta, bruto - recebido);
            long novoBruto = bruto - corte;
            if (novoBruto <= 0 || novoBruto <= recebido) {
                conta.setStatus("cancelled");
                conta.setObservacao("Estornado");
            } else {
                double proporcao = (double) novoBruto / bruto;
                long novaTaxa = (long) Numeros.arredondar(Numeros.paraCentavos(conta.getTaxa().doubleValue()) * proporcao);
                conta.setValorBruto(new BigDecimal(Numeros.deCentavos(novoBruto)));
                conta.setTaxa(new BigDecimal(Numeros.deCentavos(novaTaxa)));
                conta.setValor(new BigDecimal(Numeros.deCentavos(novoBruto - novaTaxa)));
            }
            resta -= corte;
        }
        repository.flush();
        if (resta > 0) {
            throw new ApiException("Não há valor suficiente em aberto nas contas a receber desta venda para o estorno no cartão. "
                + "Use reembolso em dinheiro ou Pix.", 409);
        }
    }
}
