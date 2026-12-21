package br.com.farmaciasaoluis.financeiro;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.comum.util.Numeros;
import br.com.farmaciasaoluis.financeiro.contas.ContaFinanceiraRepository;
import br.com.farmaciasaoluis.financeiro.contaspagar.ContaPagarService;
import br.com.farmaciasaoluis.financeiro.contasreceber.ContaReceberEntity;
import br.com.farmaciasaoluis.financeiro.contasreceber.ContaReceberService;
import br.com.farmaciasaoluis.financeiro.lancamentos.LancamentoEntity;
import br.com.farmaciasaoluis.financeiro.lancamentos.LancamentoService;
import br.com.farmaciasaoluis.financeiro.planodecontas.PlanoDeContasRepository;
import br.com.farmaciasaoluis.financeiro.taxas.TaxaEntity;
import br.com.farmaciasaoluis.financeiro.taxas.TaxaRepository;

/**
 * Porta de entrada da área financeira para as outras áreas:
 * vendas lançam a receita no caixa e nas contas a receber (e os reembolsos); compras geram as contas a pagar das notas.
 */
@Service
@Transactional
public class Financeiro {

    private final ContaFinanceiraRepository contas;
    private final PlanoDeContasRepository planoDeContas;
    private final TaxaRepository taxas;
    private final ContaPagarService contasPagar;
    private final ContaReceberService contasReceber;
    private final LancamentoService lancamentos;

    Financeiro(ContaFinanceiraRepository contas, PlanoDeContasRepository planoDeContas, TaxaRepository taxas,
               ContaPagarService contasPagar, ContaReceberService contasReceber, LancamentoService lancamentos) {
        this.contas = contas;
        this.planoDeContas = planoDeContas;
        this.taxas = taxas;
        this.contasPagar = contasPagar;
        this.contasReceber = contasReceber;
        this.lancamentos = lancamentos;
    }

    /** Dados de uma conta a pagar (usado pelas notas de entrada em Compras). */
    public record PayableInput(String description, String supplierId, String chartAccountId, String documentNumber,
                               String competenceDate, String dueDate, double amount, Integer installmentNumber,
                               Integer installmentTotal, String goodsReceiptId, String notes) {
    }

    /** Uma parcela (conta a pagar) gerada por uma nota de entrada. */
    public record ParcelaDaNota(String id, String description, String dueDate, Double amount, Double paidAmount, String status) {
    }

    /** Uma venda (ou a parte paga numa forma) para lançar no financeiro. vendidaEm: instante ISO da venda. */
    public record VendaNoFinanceiro(String vendaId, String numero, String pagamentoId, String forma, long totalCentavos,
                                    int parcelas, String vendidaEm, String clienteId, String usuarioId) {
    }

    /** Conta financeira do sistema (store_cash = caixa da loja, main_bank = banco). */
    public String accountId(String chave) {
        return contas.findByChaveDoSistema(chave)
            .orElseThrow(() -> new ApiException("Conta financeira do sistema \"" + chave + "\" não encontrada.", 500))
            .getId().toString();
    }

    /** Categoria do plano de contas do sistema (sales_revenue, purchases, transfer, sale_refund...). */
    public String chartAccountId(String chave) {
        return planoDeContas.findByChaveDoSistema(chave)
            .orElseThrow(() -> new ApiException("Conta do plano de contas \"" + chave + "\" não encontrada.", 500))
            .getId().toString();
    }

    public String insertPayable(PayableInput dados, String usuarioId) {
        return contasPagar.inserir(dados, UUID.fromString(usuarioId));
    }

    public List<ParcelaDaNota> parcelasDaNota(String notaId) {
        return contasPagar.parcelasDaNota(notaId);
    }

    public boolean temParcelaPaga(String notaId) {
        return contasPagar.temParcelaPaga(notaId);
    }

    public void cancelarParcelasDaNota(String notaId) {
        contasPagar.cancelarParcelasDaNota(notaId);
    }

    /**
     * Dinheiro entra direto no caixa da loja. Pix e cartão viram contas a receber,
     * já com a taxa e o prazo configurados para a forma de pagamento (uma por parcela, a cada 30 dias).
     */
    public void registrarVenda(VendaNoFinanceiro venda) {
        if (venda.totalCentavos() == 0) return;
        UUID receita = UUID.fromString(chartAccountId("sales_revenue"));
        UUID usuario = UUID.fromString(venda.usuarioId());
        UUID vendaId = UUID.fromString(venda.vendaId());
        if ("dinheiro".equals(venda.forma())) {
            LancamentoEntity entrada = LancamentoService.novo(UUID.fromString(accountId("store_cash")), "in",
                new BigDecimal(Numeros.deCentavos(venda.totalCentavos())), Instant.parse(venda.vendidaEm()).atOffset(ZoneOffset.UTC),
                receita, "Venda #" + venda.numero() + " (dinheiro)", usuario);
            entrada.setVendaId(vendaId);
            lancamentos.salvar(entrada);
            return;
        }
        TaxaEntity taxa = taxas.findById(venda.forma()).orElse(null);
        double percentual = taxa != null ? taxa.getTaxaPercentual().doubleValue() : 0;
        int prazo = taxa != null ? taxa.getPrazoDeRecebimentoDias() : 0;
        int parcelas = venda.parcelas();
        LocalDate competencia = LocalDate.parse(venda.vendidaEm().substring(0, 10));
        long resta = venda.totalCentavos();
        for (int i = 0; i < parcelas; i++) {
            long bruto = i == parcelas - 1 ? resta : (long) Math.floor((double) venda.totalCentavos() / parcelas);
            resta -= bruto;
            long valorDaTaxa = (long) Numeros.arredondar(bruto * percentual / 100);
            ContaReceberEntity conta = new ContaReceberEntity();
            conta.setDescricao("Venda #" + venda.numero() + " (" + venda.forma() + (parcelas > 1 ? " " + (i + 1) + "/" + parcelas : "") + ")");
            conta.setClienteId(venda.clienteId() == null ? null : UUID.fromString(venda.clienteId()));
            conta.setCategoriaId(receita);
            conta.setForma(venda.forma());
            conta.setCompetencia(competencia);
            conta.setVencimento(LocalDate.parse(Datas.somaDiasUtc(venda.vendidaEm(), prazo + 30L * i)));
            conta.setValorBruto(new BigDecimal(Numeros.deCentavos(bruto)));
            conta.setTaxa(new BigDecimal(Numeros.deCentavos(valorDaTaxa)));
            conta.setValor(new BigDecimal(Numeros.deCentavos(bruto - valorDaTaxa)));
            conta.setVendaId(vendaId);
            conta.setPagamentoDaVendaId(venda.pagamentoId() == null ? null : UUID.fromString(venda.pagamentoId()));
            conta.setCriadaPor(usuario);
            contasReceber.inserir(conta);
        }
    }

    /**
     * Reembolso de uma devolução: em dinheiro sai do caixa da loja, no Pix sai do banco;
     * no estorno do cartão, diminui as contas a receber da venda que ainda não foram recebidas.
     */
    public void registrarReembolso(String vendaId, String numero, String devolucaoId, String forma, long centavos, String usuarioId) {
        if (centavos <= 0) return;
        UUID categoria = UUID.fromString(chartAccountId("sale_refund"));
        if ("estorno_cartao".equals(forma)) {
            contasReceber.reduzirDaVenda(vendaId, centavos);
            return;
        }
        LancamentoEntity saida = LancamentoService.novo(UUID.fromString(accountId("dinheiro".equals(forma) ? "store_cash" : "main_bank")), "out",
            new BigDecimal(Numeros.deCentavos(centavos)), null, categoria, "Reembolso da venda #" + numero, UUID.fromString(usuarioId));
        saida.setVendaId(UUID.fromString(vendaId));
        saida.setDevolucaoId(UUID.fromString(devolucaoId));
        lancamentos.salvar(saida);
    }

    /** Situação de uma conta pelo valor pago: open, partial ou o rótulo de quitada (paid/received). */
    public static String statusFor(long valorCentavos, long pagoCentavos, String rotuloDeQuitada) {
        return pagoCentavos == 0 ? "open" : pagoCentavos >= valorCentavos ? rotuloDeQuitada : "partial";
    }
}
