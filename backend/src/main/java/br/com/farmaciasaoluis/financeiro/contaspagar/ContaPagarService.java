package br.com.farmaciasaoluis.financeiro.contaspagar;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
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
import br.com.farmaciasaoluis.financeiro.Financeiro;
import br.com.farmaciasaoluis.financeiro.contaspagar.dto.AjusteRequest;
import br.com.farmaciasaoluis.financeiro.contaspagar.dto.CancelamentoRequest;
import br.com.farmaciasaoluis.financeiro.contaspagar.dto.ContaAjustadaResponse;
import br.com.farmaciasaoluis.financeiro.contaspagar.dto.ContaCanceladaResponse;
import br.com.farmaciasaoluis.financeiro.contaspagar.dto.ContaPagaResponse;
import br.com.farmaciasaoluis.financeiro.contaspagar.dto.ContaPagarFiltro;
import br.com.farmaciasaoluis.financeiro.contaspagar.dto.ContaPagarRequest;
import br.com.farmaciasaoluis.financeiro.contaspagar.dto.ContaPagarResponse;
import br.com.farmaciasaoluis.financeiro.contaspagar.dto.ContasCriadasResponse;
import br.com.farmaciasaoluis.financeiro.contaspagar.dto.PagamentoRequest;
import br.com.farmaciasaoluis.financeiro.gastosfixos.GastoFixoService;
import br.com.farmaciasaoluis.financeiro.lancamentos.LancamentoEntity;
import br.com.farmaciasaoluis.financeiro.lancamentos.LancamentoService;

/**
 * Contas a pagar: cadastro (parcelado ou não), pagamento, cancelamento e ajuste de valor/vencimento.
 * inserir() é usado também pela porta de entrada do financeiro (notas de entrada).
 */
@Service
public class ContaPagarService {

    private final ContaPagarRepository repository;
    private final LancamentoService lancamentos;
    private final GastoFixoService gastosFixos;
    private final AuditoriaService auditoria;

    ContaPagarService(ContaPagarRepository repository, LancamentoService lancamentos, GastoFixoService gastosFixos,
                      AuditoriaService auditoria) {
        this.repository = repository;
        this.lancamentos = lancamentos;
        this.gastosFixos = gastosFixos;
        this.auditoria = auditoria;
    }

    /** Lista as contas, depois de gerar as dos gastos fixos do mês. */
    @Transactional
    List<ContaPagarResponse> listar(ContaPagarFiltro filtro) {
        gastosFixos.generate();
        return repository.listar(filtro.status(), Datas.dia(filtro.start()), Datas.dia(filtro.end()), filtro.supplierId());
    }

    /** Grava uma conta a pagar. Devolve o id. */
    @Transactional
    public String inserir(Financeiro.PayableInput dados, UUID usuarioId) {
        ContaPagarEntity conta = new ContaPagarEntity();
        conta.setDescricao(dados.description());
        conta.setFornecedorId(dados.supplierId() == null ? null : UUID.fromString(dados.supplierId()));
        conta.setCategoriaId(UUID.fromString(dados.chartAccountId()));
        conta.setNumeroDoDocumento(dados.documentNumber());
        conta.setCompetencia(LocalDate.parse(dados.competenceDate()));
        conta.setVencimento(LocalDate.parse(dados.dueDate()));
        conta.setValor(BigDecimal.valueOf(dados.amount()));
        conta.setParcela((short) (dados.installmentNumber() != null ? dados.installmentNumber() : 1));
        conta.setTotalDeParcelas((short) (dados.installmentTotal() != null ? dados.installmentTotal() : 1));
        conta.setNotaDeEntradaId(dados.goodsReceiptId() == null ? null : UUID.fromString(dados.goodsReceiptId()));
        conta.setObservacao(dados.notes());
        conta.setCriadaPor(usuarioId);
        return repository.saveAndFlush(conta).getId().toString();
    }

    /** Cria a conta, ou N parcelas mensais (a última fica com os centavos que sobrarem da divisão). */
    @Transactional
    ContasCriadasResponse cadastrar(ContaPagarRequest dados, UUID usuarioId) {
        String competencia = dados.competenceDate() != null ? dados.competenceDate() : dados.dueDate();
        int parcelas = dados.installments();
        long totalCentavos = Numeros.paraCentavos(dados.amount());
        long resta = totalCentavos;
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < parcelas; i++) {
            long parte = i == parcelas - 1 ? resta : (long) Math.floor((double) totalCentavos / parcelas);
            resta -= parte;
            ids.add(inserir(new Financeiro.PayableInput(
                parcelas > 1 ? dados.description() + " (" + (i + 1) + "/" + parcelas + ")" : dados.description(),
                dados.supplierId(), dados.chartAccountId(), dados.documentNumber(), competencia,
                Datas.somaMeses(dados.dueDate(), i), Numeros.de(Numeros.deCentavos(parte)), i + 1, parcelas, null, dados.notes()), usuarioId));
        }
        Map<String, Object> registro = new LinkedHashMap<>();
        registro.put("description", dados.description());
        registro.put("amount", dados.amount());
        registro.put("installments", parcelas);
        auditoria.registrar(usuarioId, "create", "payable", ids.get(0), null, registro);
        return new ContasCriadasResponse(ids);
    }

    /** Paga a conta (total ou em parte) e lança a saída na conta financeira escolhida. */
    @Transactional
    ContaPagaResponse pagar(String id, PagamentoRequest dados, UUID usuarioId) {
        String pagoEm = dados.paidAt() != null ? dados.paidAt() : Datas.hojeUtc();
        ContaPagarEntity conta = repository.buscarParaAlterar(UUID.fromString(id))
            .orElseThrow(() -> new ApiException("Conta a pagar não encontrada.", 404));
        if ("paid".equals(conta.getStatus()) || "cancelled".equals(conta.getStatus())) {
            throw new ApiException("Esta conta já está quitada ou cancelada.", 409);
        }
        long valorCentavos = Numeros.paraCentavos(conta.getValor().doubleValue());
        long emAberto = valorCentavos - Numeros.paraCentavos(conta.getValorPago().doubleValue());
        double valor = dados.amount() == null ? emAberto / 100.0 : dados.amount();
        if (Numeros.paraCentavos(valor) > emAberto) throw new ApiException("O valor pago é maior que o saldo em aberto.");
        long pagoCentavos = Numeros.paraCentavos(conta.getValorPago().doubleValue()) + Numeros.paraCentavos(valor);
        conta.setValorPago(new BigDecimal(Numeros.deCentavos(pagoCentavos)));
        conta.setStatus(Financeiro.statusFor(valorCentavos, pagoCentavos, "paid"));
        repository.saveAndFlush(conta);
        LancamentoEntity saida = LancamentoService.novo(UUID.fromString(dados.accountId()), "out", BigDecimal.valueOf(valor),
            LancamentoService.meioDia(pagoEm), conta.getCategoriaId(), "Pagamento: " + conta.getDescricao(), usuarioId);
        saida.setContaPagarId(conta.getId());
        lancamentos.salvar(saida);
        Map<String, Object> registro = new LinkedHashMap<>();
        registro.put("amount", valor);
        registro.put("paidAt", pagoEm);
        registro.put("account", dados.accountId());
        auditoria.registrar(usuarioId, "pay", "payable", id, null, registro);
        return new ContaPagaResponse(id, pagoCentavos / 100.0);
    }

    /** Cancela só se estiver em aberto e sem pagamentos. */
    @Transactional
    ContaCanceladaResponse cancelar(String id, CancelamentoRequest dados, UUID usuarioId) {
        ContaPagarEntity conta = repository.buscarParaAlterar(UUID.fromString(id))
            .filter(c -> "open".equals(c.getStatus()) && c.getValorPago().signum() == 0)
            .orElseThrow(() -> new ApiException("Só é possível cancelar contas em aberto e sem pagamentos.", 409));
        conta.setStatus("cancelled");
        String nota = "Cancelada: " + dados.reason();
        conta.setObservacao(conta.getObservacao() == null ? nota : conta.getObservacao() + " | " + nota);
        repository.saveAndFlush(conta);
        auditoria.registrar(usuarioId, "cancel", "payable", id, null, Map.of("reason", dados.reason()));
        return new ContaCanceladaResponse(id, "cancelled");
    }

    /** Confirma o valor de uma conta (ex.: a fatura de luz chegou) ou muda o vencimento de uma conta ainda não paga. */
    @Transactional
    ContaAjustadaResponse ajustar(String id, AjusteRequest dados, UUID usuarioId) {
        ContaPagarEntity conta = repository.buscarParaAlterar(UUID.fromString(id))
            .orElseThrow(() -> new ApiException("Conta a pagar não encontrada.", 404));
        if (!"open".equals(conta.getStatus()) || conta.getValorPago().signum() > 0) {
            throw new ApiException("Só dá para ajustar uma conta que ainda não teve pagamento.", 409);
        }
        Map<String, Object> antes = new LinkedHashMap<>();
        antes.put("status", conta.getStatus());
        antes.put("paidAmount", conta.getValorPago().doubleValue());
        conta.setValor(BigDecimal.valueOf(dados.amount()));
        if (dados.dueDate() != null) conta.setVencimento(LocalDate.parse(dados.dueDate()));
        conta.setEstimada(false);
        repository.saveAndFlush(conta);
        Map<String, Object> depois = new LinkedHashMap<>();
        depois.put("amount", dados.amount());
        depois.put("dueDate", dados.dueDate());
        auditoria.registrar(usuarioId, "adjust", "payable", id, antes, depois);
        return new ContaAjustadaResponse(id);
    }

    // ------------------------------------------------------------------ usados pela porta de entrada (notas de entrada)

    @Transactional(readOnly = true)
    public List<Financeiro.ParcelaDaNota> parcelasDaNota(String notaId) {
        return repository.parcelasDaNota(notaId);
    }

    @Transactional(readOnly = true)
    public boolean temParcelaPaga(String notaId) {
        return repository.findByNotaDeEntradaId(UUID.fromString(notaId)).stream().anyMatch(c -> c.getValorPago().signum() > 0);
    }

    @Transactional
    public void cancelarParcelasDaNota(String notaId) {
        for (ContaPagarEntity conta : repository.findByNotaDeEntradaId(UUID.fromString(notaId))) conta.setStatus("cancelled");
        repository.flush();
    }
}
