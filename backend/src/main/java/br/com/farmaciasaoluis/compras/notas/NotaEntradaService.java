package br.com.farmaciasaoluis.compras.notas;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.auditoria.AuditoriaService;
import br.com.farmaciasaoluis.compras.fornecedores.FornecedorService;
import br.com.farmaciasaoluis.compras.notas.dto.EstornoRequest;
import br.com.farmaciasaoluis.compras.notas.dto.NotaEntradaDetalheResponse;
import br.com.farmaciasaoluis.compras.notas.dto.NotaEntradaFiltro;
import br.com.farmaciasaoluis.compras.notas.dto.NotaEntradaRequest;
import br.com.farmaciasaoluis.compras.notas.dto.NotaEntradaResponse;
import br.com.farmaciasaoluis.compras.pedidos.PedidoCompraService;
import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.erro.ConflitoException;
import br.com.farmaciasaoluis.comum.erro.NaoEncontradoException;
import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.comum.util.Dinheiro;
import br.com.farmaciasaoluis.estoque.Estoque;
import br.com.farmaciasaoluis.financeiro.Financeiro;

/** Notas de entrada (recebimento de mercadoria): entram no estoque, atualizam o pedido e geram as contas a pagar. */
@Service
class NotaEntradaService {

    private final NotaEntradaRepository repository;
    private final FornecedorService fornecedores;
    private final PedidoCompraService pedidos;
    private final Estoque estoque;
    private final Financeiro financeiro;
    private final AuditoriaService auditoria;

    NotaEntradaService(NotaEntradaRepository repository, FornecedorService fornecedores, PedidoCompraService pedidos,
                       Estoque estoque, Financeiro financeiro, AuditoriaService auditoria) {
        this.repository = repository;
        this.fornecedores = fornecedores;
        this.pedidos = pedidos;
        this.estoque = estoque;
        this.financeiro = financeiro;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    List<NotaEntradaResponse> listar(NotaEntradaFiltro filtro) {
        return repository.listar(filtro.supplierId(), Datas.dia(filtro.start()), Datas.dia(filtro.end()));
    }

    @Transactional(readOnly = true)
    NotaEntradaDetalheResponse buscar(String id) {
        NotaEntradaResponse nota = repository.buscar(id).orElseThrow(() -> new NaoEncontradoException("Recebimento não encontrado."));
        return new NotaEntradaDetalheResponse(nota, repository.itens(id), financeiro.parcelasDaNota(id));
    }

    /** Uma parcela a pagar já conferida. */
    private record Parcela(String vencimento, BigDecimal valor) {
    }

    /**
     * Lança a nota de entrada: cria ou soma os lotes com custo rateado (frete, outras despesas e desconto
     * proporcionais ao valor de cada item), atualiza o pedido e gera as parcelas em contas a pagar.
     */
    @Transactional
    NotaEntradaDetalheResponse lancar(NotaEntradaRequest dados, UUID usuarioId) {
        for (NotaEntradaRequest.Item item : dados.items()) {
            if (item.manufactureDate() != null && item.manufactureDate().compareTo(item.expirationDate()) > 0) {
                throw new ApiException("A fabricação não pode ser depois da validade.");
            }
        }
        long produtosCentavos = 0;
        for (NotaEntradaRequest.Item item : dados.items()) produtosCentavos += Dinheiro.centavos(Dinheiro.vezes(item.unitCost(), item.quantity()));
        if (produtosCentavos <= 0) throw new ApiException("O valor dos produtos da nota deve ser maior que zero.");
        long totalCentavos = produtosCentavos + Dinheiro.centavos(dados.freight()) + Dinheiro.centavos(dados.otherCosts()) - Dinheiro.centavos(dados.discount());
        if (totalCentavos < 0) throw new ApiException("O desconto não pode ser maior que o valor da nota.");

        FornecedorService.FornecedorAtivo fornecedor = fornecedores.ativo(dados.supplierId())
            .orElseThrow(() -> new NaoEncontradoException("Fornecedor não encontrado ou inativo."));
        if (dados.purchaseOrderId() != null) pedidos.travarParaReceber(dados.purchaseOrderId(), dados.supplierId());

        NotaEntradaEntity nota = new NotaEntradaEntity();
        nota.setFornecedorId(UUID.fromString(dados.supplierId()));
        nota.setPedidoId(dados.purchaseOrderId() == null ? null : UUID.fromString(dados.purchaseOrderId()));
        nota.setNumeroDaNota(dados.invoiceNumber());
        nota.setSerie(dados.invoiceSeries());
        nota.setChaveDeAcesso(dados.invoiceKey());
        nota.setEmissao(LocalDate.parse(dados.issueDate()));
        nota.setTotalDosProdutos(Dinheiro.reais(produtosCentavos));
        nota.setFrete(dados.freight());
        nota.setOutrasDespesas(dados.otherCosts());
        nota.setDesconto(dados.discount());
        nota.setTotal(Dinheiro.reais(totalCentavos));
        nota.setObservacao(dados.notes());
        nota.setCriadoPor(usuarioId);
        String notaId = repository.saveAndFlush(nota).getId().toString();

        String usuario = usuarioId.toString();
        Map<String, Integer> recebidoPorProduto = new LinkedHashMap<>();
        for (NotaEntradaRequest.Item item : dados.items()) {
            BigDecimal custoFinal = item.unitCost().multiply(BigDecimal.valueOf(totalCentavos))
                .divide(BigDecimal.valueOf(produtosCentavos), 4, RoundingMode.HALF_UP);
            Estoque.LoteRecebido lote = estoque.darEntrada(new Estoque.EntradaEmLote(item.productId(), item.lotNumber(),
                item.manufactureDate(), item.expirationDate(), item.quantity(), custoFinal, usuario,
                "purchase", dados.supplierId(), notaId, "goods_receipt", notaId, "NF " + dados.invoiceNumber() + " - " + fornecedor.nome()));
            NotaEntradaItemEntity linha = new NotaEntradaItemEntity();
            linha.setNota(nota);
            linha.setProdutoId(UUID.fromString(item.productId()));
            linha.setLoteId(UUID.fromString(lote.loteId()));
            linha.setQuantidade(item.quantity());
            linha.setCustoNaNota(item.unitCost());
            linha.setCustoFinal(custoFinal);
            nota.getItens().add(linha);
            recebidoPorProduto.merge(item.productId(), item.quantity(), Integer::sum);
        }
        repository.saveAndFlush(nota);
        if (dados.purchaseOrderId() != null) pedidos.registrarRecebimento(dados.purchaseOrderId(), recebidoPorProduto, false);

        // Parcelas: informadas na tela ou uma única no prazo padrão do fornecedor
        List<Parcela> parcelas = new ArrayList<>();
        if (dados.installments() != null && !dados.installments().isEmpty()) {
            for (NotaEntradaRequest.Parcela parcela : dados.installments()) parcelas.add(new Parcela(parcela.dueDate(), parcela.amount()));
        } else {
            parcelas.add(new Parcela(Datas.somaDias(dados.issueDate(), fornecedor.prazoDePagamentoDias()), Dinheiro.reais(totalCentavos)));
        }
        long somaDasParcelas = parcelas.stream().mapToLong(parcela -> Dinheiro.centavos(parcela.valor())).sum();
        if (totalCentavos > 0 && somaDasParcelas != totalCentavos) {
            throw new ApiException("A soma das parcelas (R$ " + Dinheiro.reais(somaDasParcelas)
                + ") deve ser igual ao total da nota (R$ " + Dinheiro.reais(totalCentavos) + ").");
        }
        if (totalCentavos > 0) {
            String compras = financeiro.categoriaDoSistema("purchases");
            for (int i = 0; i < parcelas.size(); i++) {
                Parcela parcela = parcelas.get(i);
                financeiro.lancarContaPagar(new Financeiro.NovaContaPagar(
                    "NF " + dados.invoiceNumber() + " - " + fornecedor.nome() + (parcelas.size() > 1 ? " (" + (i + 1) + "/" + parcelas.size() + ")" : ""),
                    dados.supplierId(), compras, dados.invoiceNumber(), dados.issueDate(), parcela.vencimento(), parcela.valor(),
                    i + 1, parcelas.size(), notaId, null), usuario);
            }
        }
        Map<String, Object> registro = new LinkedHashMap<>();
        registro.put("invoiceNumber", dados.invoiceNumber());
        registro.put("supplierId", dados.supplierId());
        registro.put("total", Dinheiro.reais(totalCentavos));
        registro.put("items", dados.items().size());
        auditoria.registrar(usuarioId, "create", "goods_receipt", notaId, null, registro);
        return buscar(notaId);
    }

    /** Estorna uma nota lançada por engano. Exige que os lotes ainda tenham o saldo recebido e que nada tenha sido pago. */
    @Transactional
    NotaEntradaDetalheResponse estornar(String id, EstornoRequest dados, UUID usuarioId) {
        NotaEntradaEntity nota = repository.buscarParaAlterar(UUID.fromString(id)).orElseThrow(() -> new NaoEncontradoException("Recebimento não encontrado."));
        if (!"posted".equals(nota.getStatus())) throw new ConflitoException("Este recebimento já foi estornado.");
        if (financeiro.temParcelaPaga(id)) throw new ConflitoException("Há parcelas desta nota já pagas. Estorne os pagamentos antes.");
        Map<String, Integer> estornadoPorProduto = new LinkedHashMap<>();
        for (NotaEntradaItemEntity item : nota.getItens()) {
            estoque.alterarSaldo(Estoque.AlteracaoDeSaldo.de(item.getLoteId().toString(), -item.getQuantidade(), "adjustment", usuarioId.toString())
                .comObservacao("Estorno da NF " + nota.getNumeroDaNota() + ": " + dados.reason()).comOrigem("goods_receipt_cancel", id));
            estornadoPorProduto.merge(item.getProdutoId().toString(), item.getQuantidade(), Integer::sum);
        }
        if (nota.getPedidoId() != null) pedidos.registrarRecebimento(nota.getPedidoId().toString(), estornadoPorProduto, true);
        financeiro.cancelarParcelasDaNota(id);
        nota.setStatus("cancelled");
        String estorno = "Estornado: " + dados.reason();
        nota.setObservacao(nota.getObservacao() == null ? estorno : nota.getObservacao() + " | " + estorno);
        repository.saveAndFlush(nota);
        auditoria.registrar(usuarioId, "cancel", "goods_receipt", id, null, Map.of("reason", dados.reason()));
        return buscar(id);
    }
}
