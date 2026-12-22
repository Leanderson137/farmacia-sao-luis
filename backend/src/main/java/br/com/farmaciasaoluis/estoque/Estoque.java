package br.com.farmaciasaoluis.estoque;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.erro.ConflitoException;
import br.com.farmaciasaoluis.comum.erro.NaoEncontradoException;
import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.comum.util.Dinheiro;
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
    public record LoteTravado(String id, String produtoId, String numero, int quantidade, BigDecimal custoUnitario, String situacao, String validade) {
    }

    /**
     * Uma alteração de saldo. tipo: entry, purchase, sale, sale_return, adjustment, inventory ou loss.
     * custoInformado: custo gravado na movimentação (padrão: custo atual do lote). Usado nas entradas.
     */
    public record AlteracaoDeSaldo(String loteId, long diferenca, String tipo, String usuarioId, String observacao, String motivoDaPerda,
                                   String origemTipo, String origemId, BigDecimal custoInformado) {

        public static AlteracaoDeSaldo de(String loteId, long diferenca, String tipo, String usuarioId) {
            return new AlteracaoDeSaldo(loteId, diferenca, tipo, usuarioId, null, null, null, null, null);
        }

        public AlteracaoDeSaldo comObservacao(String texto) {
            return new AlteracaoDeSaldo(loteId, diferenca, tipo, usuarioId, texto, motivoDaPerda, origemTipo, origemId, custoInformado);
        }

        public AlteracaoDeSaldo comMotivoDaPerda(String motivo) {
            return new AlteracaoDeSaldo(loteId, diferenca, tipo, usuarioId, observacao, motivo, origemTipo, origemId, custoInformado);
        }

        /** De onde veio a alteração (ex.: "sale" e o id da venda). */
        public AlteracaoDeSaldo comOrigem(String tipoDaOrigem, String idDaOrigem) {
            return new AlteracaoDeSaldo(loteId, diferenca, tipo, usuarioId, observacao, motivoDaPerda, tipoDaOrigem, idDaOrigem, custoInformado);
        }
    }

    /** Resultado de uma alteração de saldo. */
    public record SaldoAlterado(String movimentacaoId, int saldoDepois, BigDecimal custoUnitario, LoteTravado lote) {
    }

    /** Entrada em lote. tipo: entry ou purchase. */
    public record EntradaEmLote(String produtoId, String numeroDoLote, String fabricacao, String validade,
                                long quantidade, BigDecimal custoUnitario, String usuarioId, String tipo, String fornecedorId,
                                String notaDeEntradaId, String origemTipo, String origemId, String observacao) {
    }

    /** Resultado de uma entrada: o lote (novo ou existente) e o custo do lote depois da entrada. */
    public record LoteRecebido(String loteId, boolean criado, BigDecimal custoUnitario) {
    }

    public LoteTravado travarLote(String loteId) {
        return travado(travar(loteId));
    }

    private LoteEntity travar(String loteId) {
        return lotes.buscarParaAlterar(UUID.fromString(loteId)).orElseThrow(() -> new NaoEncontradoException("Lote não encontrado."));
    }

    private static LoteTravado travado(LoteEntity lote) {
        return new LoteTravado(lote.getId().toString(), lote.getProdutoId().toString(), lote.getNumero(), lote.getQuantidade(),
            lote.getCustoUnitario(), lote.getStatus(), lote.getValidade().toString());
    }

    /** Muda o saldo do lote e grava a movimentação. Perda que zera o lote marca o lote como descartado. */
    public SaldoAlterado alterarSaldo(AlteracaoDeSaldo alteracao) {
        if (alteracao.diferenca() == 0) {
            throw new ApiException("A quantidade da movimentação deve ser diferente de zero.");
        }
        LoteEntity lote = travar(alteracao.loteId());
        if ("discarded".equals(lote.getStatus()) && alteracao.diferenca() > 0) {
            throw new ApiException("O lote " + lote.getNumero() + " foi descartado e não pode receber entradas.");
        }
        long saldo = lote.getQuantidade() + alteracao.diferenca();
        if (saldo < 0) {
            throw new ApiException("Saldo insuficiente no lote " + lote.getNumero() + ": disponível " + lote.getQuantidade()
                + ", solicitado " + Math.abs(alteracao.diferenca()) + ".");
        }
        boolean perda = "loss".equals(alteracao.tipo());
        lote.setQuantidade((int) saldo);
        if (perda && saldo == 0) lote.setStatus("discarded");

        MovimentacaoEntity movimentacao = new MovimentacaoEntity();
        movimentacao.setLoteId(lote.getId());
        movimentacao.setUsuarioId(UUID.fromString(alteracao.usuarioId()));
        movimentacao.setTipo(alteracao.tipo());
        movimentacao.setQuantidade((int) alteracao.diferenca());
        movimentacao.setSaldoDepois((int) saldo);
        movimentacao.setCustoUnitario(alteracao.custoInformado() != null ? alteracao.custoInformado() : lote.getCustoUnitario());
        movimentacao.setMotivoDaPerda(perda ? (alteracao.motivoDaPerda() != null ? alteracao.motivoDaPerda() : "outro") : null);
        movimentacao.setObservacao(alteracao.observacao());
        movimentacao.setOrigemTipo(alteracao.origemTipo());
        movimentacao.setOrigemId(alteracao.origemId() == null ? null : UUID.fromString(alteracao.origemId()));
        String movimentacaoId = movimentacoes.save(movimentacao).getId().toString();
        lotes.flush();
        return new SaldoAlterado(movimentacaoId, (int) saldo, lote.getCustoUnitario(), travado(lote));
    }

    /**
     * Dá entrada de mercadoria em um lote. Se o lote (produto + número) já existir,
     * soma a quantidade e recalcula o custo do lote pela média ponderada.
     */
    public LoteRecebido darEntrada(EntradaEmLote entrada) {
        if (entrada.quantidade() <= 0) {
            throw new ApiException("A quantidade de entrada deve ser maior que zero.");
        }
        UUID produtoId = UUID.fromString(entrada.produtoId());
        UUID fornecedorId = entrada.fornecedorId() == null ? null : UUID.fromString(entrada.fornecedorId());
        LoteEntity lote = lotes.buscarDoProdutoParaAlterar(produtoId, entrada.numeroDoLote()).orElse(null);
        boolean criado = lote == null;
        BigDecimal custoDoLote = entrada.custoUnitario();
        if (lote != null) {
            String validade = lote.getValidade().toString();
            if (!validade.equals(entrada.validade())) {
                String[] partes = validade.split("-");
                throw new ConflitoException("O lote " + entrada.numeroDoLote() + " já existe com validade " + partes[2] + "/" + partes[1] + "/" + partes[0]
                    + ". Confira o número do lote e a validade.");
            }
            if ("discarded".equals(lote.getStatus())) {
                throw new ConflitoException("O lote " + entrada.numeroDoLote() + " foi descartado. Cadastre a entrada com outro número de lote.");
            }
            BigDecimal valorTotal = Dinheiro.vezes(lote.getCustoUnitario(), lote.getQuantidade())
                .add(Dinheiro.vezes(entrada.custoUnitario(), entrada.quantidade()));
            custoDoLote = valorTotal.divide(BigDecimal.valueOf(lote.getQuantidade() + entrada.quantidade()), 4, RoundingMode.HALF_UP);
            lote.setCustoUnitario(custoDoLote);
            if (fornecedorId != null) lote.setFornecedorId(fornecedorId);
        } else {
            lote = new LoteEntity();
            lote.setProdutoId(produtoId);
            lote.setNumero(entrada.numeroDoLote());
            lote.setFabricacao(entrada.fabricacao() == null ? null : LocalDate.parse(entrada.fabricacao()));
            lote.setValidade(LocalDate.parse(entrada.validade()));
            lote.setCustoUnitario(entrada.custoUnitario());
            lote.setFornecedorId(fornecedorId);
            lote.setNotaDeEntradaId(entrada.notaDeEntradaId() == null ? null : UUID.fromString(entrada.notaDeEntradaId()));
            lotes.saveAndFlush(lote);
        }
        alterarSaldo(new AlteracaoDeSaldo(lote.getId().toString(), entrada.quantidade(), entrada.tipo(), entrada.usuarioId(), entrada.observacao(), null,
            entrada.origemTipo(), entrada.origemId(), entrada.custoUnitario()));
        // Toda entrada ativa o produto: os da tabela da ANVISA ficam inativos até a farmácia receber o primeiro lote.
        avisos.publishEvent(new EntradaNoEstoque(produtoId, entrada.custoUnitario()));
        return new LoteRecebido(lote.getId().toString(), criado, custoDoLote);
    }

    /** Um lote que pode sair na venda: saldo e custo. */
    public record LoteParaVenda(String id, int quantidade, BigDecimal custoUnitario) {
    }

    /** FEFO: os lotes válidos do produto, o que vence antes primeiro (travados até o fim da venda). */
    public List<LoteParaVenda> lotesParaVenda(String produtoId) {
        return lotes.lotesParaVenda(UUID.fromString(produtoId)).stream()
            .map(l -> new LoteParaVenda(l.getId().toString(), l.getQuantidade(), l.getCustoUnitario())).toList();
    }

    /** Situação do lote para a devolução: vencido ou descartado não volta para o estoque. */
    public boolean vencidoOuDescartado(String loteId) {
        return lotes.findById(UUID.fromString(loteId))
            .map(l -> "discarded".equals(l.getStatus()) || l.getValidade().isBefore(LocalDate.now(Datas.FUSO))).orElse(true);
    }

    /** Atualiza o status de validade dos lotes e cria os alertas, como a rotina diária faz. */
    @Transactional
    public void verificarValidades() {
        alertas.verificarValidades();
    }
}
