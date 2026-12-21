package br.com.farmaciasaoluis.estoque;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.util.Numeros;
import br.com.farmaciasaoluis.estoque.lotes.LoteEntity;
import br.com.farmaciasaoluis.estoque.lotes.LoteRepository;
import br.com.farmaciasaoluis.estoque.movimentacoes.MovimentacaoEntity;
import br.com.farmaciasaoluis.estoque.movimentacoes.MovimentacaoRepository;
import br.com.farmaciasaoluis.estoque.validade.AlertaService;

/**
 * Porta de entrada da área de estoque para as outras áreas (vendas, compras, tarefas).
 *
 * <p>É o único lugar que altera o saldo de um lote: trava o lote, confere o saldo, atualiza a quantidade
 * e grava a movimentação. Vendas, compras, inventário e ajustes passam por aqui.
 * Os métodos precisam de uma transação já aberta por quem chama (@Transactional).
 */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class Estoque {

    /**
     * Situação de um lote (l) do produto (p), em SQL, para usar dentro das consultas:
     * discarded (descartado), expired (vencido), expiring_soon (vence em breve) ou active.
     */
    public static final String SITUACAO_DO_LOTE = """
        CASE
          WHEN l.status = 'discarded' THEN 'discarded'
          WHEN l.expiration_date < CURRENT_DATE THEN 'expired'
          WHEN l.expiration_date <= CURRENT_DATE + p.alert_days_before_expiry THEN 'expiring_soon'
          ELSE 'active'
        END""";

    private final LoteRepository lotes;
    private final MovimentacaoRepository movimentacoes;
    private final AlertaService alertas;
    private final ApplicationEventPublisher avisos;

    Estoque(LoteRepository lotes, MovimentacaoRepository movimentacoes, AlertaService alertas, ApplicationEventPublisher avisos) {
        this.lotes = lotes;
        this.movimentacoes = movimentacoes;
        this.alertas = alertas;
        this.avisos = avisos;
    }

    /** Lote travado para alteração (ninguém mais altera até o fim da transação). */
    public record LockedLot(String id, String productId, String lotNumber, int quantity, double unitCost, String status, String expirationDate) {
    }

    /**
     * Uma alteração de saldo. type: entry, purchase, sale, sale_return, adjustment, inventory ou loss.
     * unitCostOverride: custo gravado na movimentação (padrão: custo atual do lote). Usado nas entradas.
     */
    public record StockChange(String lotId, long delta, String type, String userId, String reason, String lossReason,
                              String refType, String refId, Double unitCostOverride) {

        public static StockChange of(String lotId, long delta, String type, String userId) {
            return new StockChange(lotId, delta, type, userId, null, null, null, null, null);
        }

        public StockChange reason(String value) {
            return new StockChange(lotId, delta, type, userId, value, lossReason, refType, refId, unitCostOverride);
        }

        public StockChange lossReason(String value) {
            return new StockChange(lotId, delta, type, userId, reason, value, refType, refId, unitCostOverride);
        }

        public StockChange ref(String type, String id) {
            return new StockChange(lotId, delta, this.type, userId, reason, lossReason, type, id, unitCostOverride);
        }
    }

    /** Resultado de uma alteração de saldo. */
    public record Applied(String movementId, int balanceAfter, double unitCost, LockedLot lot) {
    }

    /** Entrada em lote. type: entry ou purchase. */
    public record ReceiveIntoLot(String productId, String lotNumber, String manufactureDate, String expirationDate,
                                 long quantity, double unitCost, String userId, String type, String supplierId,
                                 String goodsReceiptId, String refType, String refId, String reason) {
    }

    /** Resultado de uma entrada: o lote (novo ou existente) e o custo do lote depois da entrada. */
    public record Received(String lotId, boolean created, double unitCost) {
    }

    public LockedLot lockLot(String lotId) {
        return travado(travar(lotId));
    }

    private LoteEntity travar(String lotId) {
        return lotes.buscarParaAlterar(UUID.fromString(lotId)).orElseThrow(() -> new ApiException("Lote não encontrado.", 404));
    }

    private static LockedLot travado(LoteEntity lote) {
        return new LockedLot(lote.getId().toString(), lote.getProdutoId().toString(), lote.getNumero(), lote.getQuantidade(),
            lote.getCustoUnitario().doubleValue(), lote.getStatus(), lote.getValidade().toString());
    }

    /** Muda o saldo do lote e grava a movimentação. Perda que zera o lote marca o lote como descartado. */
    public Applied applyStockChange(StockChange change) {
        if (!Numeros.inteiroSeguro(change.delta()) || change.delta() == 0) {
            throw new ApiException("A quantidade da movimentação deve ser diferente de zero.");
        }
        LoteEntity lote = travar(change.lotId());
        if ("discarded".equals(lote.getStatus()) && change.delta() > 0) {
            throw new ApiException("O lote " + lote.getNumero() + " foi descartado e não pode receber entradas.");
        }
        long saldo = lote.getQuantidade() + change.delta();
        if (saldo < 0) {
            throw new ApiException("Saldo insuficiente no lote " + lote.getNumero() + ": disponível " + lote.getQuantidade()
                + ", solicitado " + Math.abs(change.delta()) + ".");
        }
        boolean perda = "loss".equals(change.type());
        lote.setQuantidade((int) saldo);
        if (perda && saldo == 0) lote.setStatus("discarded");

        MovimentacaoEntity movimentacao = new MovimentacaoEntity();
        movimentacao.setLoteId(lote.getId());
        movimentacao.setUsuarioId(UUID.fromString(change.userId()));
        movimentacao.setTipo(change.type());
        movimentacao.setQuantidade((int) change.delta());
        movimentacao.setSaldoDepois((int) saldo);
        movimentacao.setCustoUnitario(change.unitCostOverride() != null ? BigDecimal.valueOf(change.unitCostOverride()) : lote.getCustoUnitario());
        movimentacao.setMotivoDaPerda(perda ? (change.lossReason() != null ? change.lossReason() : "outro") : null);
        movimentacao.setObservacao(change.reason());
        movimentacao.setOrigemTipo(change.refType());
        movimentacao.setOrigemId(change.refId() == null ? null : UUID.fromString(change.refId()));
        String movimentacaoId = movimentacoes.save(movimentacao).getId().toString();
        lotes.flush();
        return new Applied(movimentacaoId, (int) saldo, lote.getCustoUnitario().doubleValue(), travado(lote));
    }

    /**
     * Dá entrada de mercadoria em um lote. Se o lote (produto + número) já existir,
     * soma a quantidade e recalcula o custo do lote pela média ponderada.
     */
    public Received receiveIntoLot(ReceiveIntoLot input) {
        if (!Numeros.inteiroSeguro(input.quantity()) || input.quantity() <= 0) {
            throw new ApiException("A quantidade de entrada deve ser maior que zero.");
        }
        UUID produtoId = UUID.fromString(input.productId());
        UUID fornecedorId = input.supplierId() == null ? null : UUID.fromString(input.supplierId());
        LoteEntity lote = lotes.buscarDoProdutoParaAlterar(produtoId, input.lotNumber()).orElse(null);
        boolean criado = lote == null;
        double custoDoLote = input.unitCost();
        if (lote != null) {
            String validade = lote.getValidade().toString();
            if (!validade.equals(input.expirationDate())) {
                String[] partes = validade.split("-");
                throw new ApiException("O lote " + input.lotNumber() + " já existe com validade " + partes[2] + "/" + partes[1] + "/" + partes[0]
                    + ". Confira o número do lote e a validade.", 409);
            }
            if ("discarded".equals(lote.getStatus())) {
                throw new ApiException("O lote " + input.lotNumber() + " foi descartado. Cadastre a entrada com outro número de lote.", 409);
            }
            double quantidade = lote.getQuantidade();
            double custo = lote.getCustoUnitario().doubleValue();
            custoDoLote = Numeros.arredondar(((quantidade * custo + input.quantity() * input.unitCost()) / (quantidade + input.quantity())) * 10000) / 10000;
            lote.setCustoUnitario(BigDecimal.valueOf(custoDoLote));
            if (fornecedorId != null) lote.setFornecedorId(fornecedorId);
        } else {
            lote = new LoteEntity();
            lote.setProdutoId(produtoId);
            lote.setNumero(input.lotNumber());
            lote.setFabricacao(input.manufactureDate() == null ? null : LocalDate.parse(input.manufactureDate()));
            lote.setValidade(LocalDate.parse(input.expirationDate()));
            lote.setCustoUnitario(BigDecimal.valueOf(input.unitCost()));
            lote.setFornecedorId(fornecedorId);
            lote.setNotaDeEntradaId(input.goodsReceiptId() == null ? null : UUID.fromString(input.goodsReceiptId()));
            lotes.saveAndFlush(lote);
        }
        applyStockChange(new StockChange(lote.getId().toString(), input.quantity(), input.type(), input.userId(), input.reason(), null,
            input.refType(), input.refId(), input.unitCost()));
        // Toda entrada ativa o produto: os da tabela da ANVISA ficam inativos até a farmácia receber o primeiro lote.
        avisos.publishEvent(new EntradaNoEstoque(produtoId, input.unitCost()));
        return new Received(lote.getId().toString(), criado, custoDoLote);
    }

    /** Um lote que pode sair na venda: saldo e custo. */
    public record LoteParaVenda(String id, int quantity, double unitCost) {
    }

    /** FEFO: os lotes válidos do produto, o que vence antes primeiro (travados até o fim da venda). */
    public List<LoteParaVenda> lotesParaVenda(String produtoId) {
        return lotes.lotesParaVenda(UUID.fromString(produtoId)).stream()
            .map(l -> new LoteParaVenda(l.getId().toString(), l.getQuantidade(), l.getCustoUnitario().doubleValue())).toList();
    }

    /** Situação do lote para a devolução: vencido ou descartado não volta para o estoque. */
    public boolean vencidoOuDescartado(String loteId) {
        return lotes.findById(UUID.fromString(loteId))
            .map(l -> "discarded".equals(l.getStatus()) || l.getValidade().isBefore(LocalDate.now())).orElse(true);
    }

    /** Atualiza o status de validade dos lotes e cria os alertas, como a rotina diária faz. */
    @Transactional
    public void verificarValidades() {
        alertas.checkExpirations();
    }
}
