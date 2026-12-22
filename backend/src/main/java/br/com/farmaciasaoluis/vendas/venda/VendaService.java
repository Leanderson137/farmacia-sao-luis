package br.com.farmaciasaoluis.vendas.venda;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.auditoria.AuditoriaService;
import br.com.farmaciasaoluis.clientes.ClienteService;
import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.erro.NaoEncontradoException;
import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.comum.util.Dinheiro;
import br.com.farmaciasaoluis.comum.validacao.Validacao;
import br.com.farmaciasaoluis.configuracoes.NotasFiscais;
import br.com.farmaciasaoluis.controlados.ControladosService;
import br.com.farmaciasaoluis.estoque.Estoque;
import br.com.farmaciasaoluis.financeiro.Financeiro;
import br.com.farmaciasaoluis.vendas.venda.dto.ComprovanteResponse;
import br.com.farmaciasaoluis.vendas.venda.dto.VendaFiltro;
import br.com.farmaciasaoluis.vendas.venda.dto.VendaRegistradaResponse;
import br.com.farmaciasaoluis.vendas.venda.dto.VendaRequest;
import br.com.farmaciasaoluis.vendas.venda.dto.VendaResumoResponse;

/**
 * Venda no caixa (PDV) e o histórico de vendas.
 *
 * <p>Registrar uma venda: escolhe os lotes ({@link SeparacaoDeLotes}), calcula os valores ({@link CalculoDaVenda}), grava,
 * baixa o estoque, lança no financeiro, guarda a receita retida e coloca a NFC-e na fila.
 */
@Service
class VendaService {

    private final VendaRepository repository;
    private final ClienteService clientes;
    private final SeparacaoDeLotes lotes;
    private final Estoque estoque;
    private final Financeiro financeiro;
    private final ControladosService controlados;
    private final NotasFiscais notasFiscais;
    private final AuditoriaService auditoria;
    private final Validacao validacao;

    VendaService(VendaRepository repository, ClienteService clientes, SeparacaoDeLotes lotes, Estoque estoque, Financeiro financeiro,
                 ControladosService controlados, NotasFiscais notasFiscais, AuditoriaService auditoria,
                 Validacao validacao) {
        this.repository = repository;
        this.clientes = clientes;
        this.lotes = lotes;
        this.estoque = estoque;
        this.financeiro = financeiro;
        this.controlados = controlados;
        this.notasFiscais = notasFiscais;
        this.auditoria = auditoria;
        this.validacao = validacao;
    }

    // ------------------------------------------------------------------ histórico

    @Transactional(readOnly = true)
    List<VendaResumoResponse> listar(VendaFiltro filtro) {
        String busca = (filtro.search() == null ? "" : filtro.search().strip()).replaceFirst("^#", "");
        if (busca.length() > 80) busca = busca.substring(0, 80);
        return repository.listar(busca, busca.replaceAll("\\D", ""), Datas.dia(filtro.date()), Datas.dia(filtro.start()),
            Datas.dia(filtro.end()), filtro.status());
    }

    /** Comprovante pelo número da venda (aceita "#123"). */
    @Transactional(readOnly = true)
    ComprovanteResponse comprovante(String numeroInformado) {
        String numero = numeroInformado.strip().replaceFirst("^#", "");
        if (!numero.matches("^\\d{1,18}$")) throw new ApiException("Informe um número de venda válido.");
        ComprovanteResponse.Venda venda = repository.porNumero(numero).orElseThrow(() -> new NaoEncontradoException("Venda não encontrada."));
        String id = venda.id();
        return new ComprovanteResponse(venda, repository.itens(id), repository.pagamentos(id), repository.devolucoes(id),
            repository.receita(id).orElse(null));
    }

    // ------------------------------------------------------------------ caixa

    /** Registra a venda inteira de uma vez: se algo der errado em qualquer passo, nada é gravado. */
    @Transactional
    VendaRegistradaResponse registrar(VendaRequest dados, UUID vendedor) {
        Map<String, ItemPedido> pedidos = ItemPedido.juntarPorProduto(dados.items());
        ClienteService.ClienteDaVenda cliente = buscarCliente(dados.customerId());
        SeparacaoDeLotes.Separados separados = lotes.separar(pedidos);
        conferirReceita(dados, separados);
        CalculoDaVenda calculo = CalculoDaVenda.de(separados.partes(), descontos(pedidos), dados.saleDiscountPercent());
        VendaEntity venda = repository.saveAndFlush(montar(dados, cliente, calculo, vendedor));

        baixarEstoque(venda, calculo, vendedor);
        lancarNoFinanceiro(venda, calculo, cliente, vendedor);
        String vendaId = venda.getId().toString();
        if (!separados.retemReceita().isEmpty()) controlados.registrarReceita(vendaId, dados.prescription(), vendedor);
        notasFiscais.colocarNaFila(vendaId);
        if (temDescontoManual(dados, pedidos)) auditarDesconto(venda, vendedor);
        return resposta(venda);
    }

    /** O cliente identificado pelo CPF, ou null na venda sem cliente. */
    private ClienteService.ClienteDaVenda buscarCliente(String id) {
        if (id == null) return null;
        return clientes.buscarParaVenda(id)
            .orElseThrow(() -> new NaoEncontradoException("Cliente não encontrado. Pesquise o CPF novamente."));
    }

    /** Controlados exigem os dados da receita retida; os outros sob prescrição, só a confirmação de que ela foi apresentada. */
    private void conferirReceita(VendaRequest dados, SeparacaoDeLotes.Separados separados) {
        if (!separados.retemReceita().isEmpty()) {
            if (dados.prescription() == null) {
                throw new ApiException("Esta venda tem medicamento que exige retenção de receita. Preencha os dados da receita.");
            }
            validacao.conferir(dados.prescription());
        } else if (!separados.apresentaReceita().isEmpty() && !Boolean.TRUE.equals(dados.prescriptionPresented())) {
            throw new ApiException("Confirme que a receita foi apresentada para: " + String.join(", ", separados.apresentaReceita()) + ".");
        }
    }

    private static Map<String, BigDecimal> descontos(Map<String, ItemPedido> pedidos) {
        Map<String, BigDecimal> descontos = new LinkedHashMap<>();
        pedidos.forEach((produtoId, pedido) -> descontos.put(produtoId, pedido.desconto()));
        return descontos;
    }

    private static boolean temDescontoManual(VendaRequest dados, Map<String, ItemPedido> pedidos) {
        return dados.saleDiscountPercent().signum() > 0 || pedidos.values().stream().anyMatch(pedido -> pedido.desconto().signum() > 0);
    }

    // ------------------------------------------------------------------ gravação

    private static VendaEntity montar(VendaRequest dados, ClienteService.ClienteDaVenda cliente, CalculoDaVenda calculo, UUID vendedor) {
        VendaEntity venda = new VendaEntity();
        if (cliente != null) {
            venda.setNomeDoCliente(cliente.nome());
            venda.setClienteId(UUID.fromString(cliente.id()));
            venda.setCpfDoCliente(cliente.cpf());
        }
        venda.setSubtotal(Dinheiro.reais(calculo.subtotal()));
        venda.setDescontoDeCampanhas(Dinheiro.reais(calculo.descontoDasCampanhas()));
        venda.setDescontoNosItens(Dinheiro.reais(calculo.descontoDosItens()));
        venda.setDescontoNaVenda(Dinheiro.reais(calculo.descontoDaVenda()));
        venda.setDescontoTotal(Dinheiro.reais(calculo.descontoTotal()));
        venda.setTotal(Dinheiro.reais(calculo.total()));
        venda.setCustoTotal(Dinheiro.custo(calculo.custoTotal()));
        venda.setVendidaPor(vendedor);
        for (CalculoDaVenda.Parte parte : calculo.partes()) venda.getItens().add(item(venda, parte));
        venda.getPagamentos().add(pagamento(venda, dados, calculo.total()));
        return venda;
    }

    private static VendaItemEntity item(VendaEntity venda, CalculoDaVenda.Parte parte) {
        VendaItemEntity item = new VendaItemEntity();
        item.setVenda(venda);
        item.setProdutoId(UUID.fromString(parte.produtoId));
        item.setLoteId(UUID.fromString(parte.loteId));
        item.setQuantidade((int) parte.quantidade);
        item.setPrecoUnitario(Dinheiro.reais(parte.preco));
        item.setCustoUnitario(parte.custo);
        item.setCampanhaId(parte.campanhaId == null ? null : UUID.fromString(parte.campanhaId));
        item.setNomeDaCampanha(parte.campanhaNome);
        item.setDescontoDaCampanha(Dinheiro.reais(parte.descontoDaCampanha));
        item.setDescontoDoItem(Dinheiro.reais(parte.descontoDoItem()));
        item.setDescontoDaVenda(Dinheiro.reais(parte.descontoDaVenda()));
        item.setTotalDaLinha(Dinheiro.reais(parte.liquido()));
        return item;
    }

    /** No dinheiro confere o valor recebido e calcula o troco; nas outras formas, guarda os dados do comprovante. */
    private static VendaPagamentoEntity pagamento(VendaEntity venda, VendaRequest dados, long total) {
        String forma = dados.paymentMethod();
        boolean dinheiro = "dinheiro".equals(forma);
        boolean credito = "credito".equals(forma);
        long recebido = dinheiro ? Dinheiro.centavos(dados.cashReceived()) : total;
        if (recebido < total) throw new ApiException("O valor recebido é menor que o total da venda.");
        VendaPagamentoEntity pagamento = new VendaPagamentoEntity();
        pagamento.setVenda(venda);
        pagamento.setForma(forma);
        pagamento.setValor(Dinheiro.reais(total));
        pagamento.setValorRecebido(Dinheiro.reais(recebido));
        pagamento.setTroco(Dinheiro.reais(recebido - total));
        pagamento.setParcelas((short) (credito ? dados.installments() : 1));
        pagamento.setBandeira(credito || "debito".equals(forma) ? dados.cardBrand() : null);
        pagamento.setCodigoDeAutorizacao(dinheiro ? null : dados.authorizationCode());
        pagamento.setNsu(dinheiro ? null : dados.nsu());
        return pagamento;
    }

    // ------------------------------------------------------------------ o que a venda muda nas outras áreas

    private void baixarEstoque(VendaEntity venda, CalculoDaVenda calculo, UUID vendedor) {
        for (CalculoDaVenda.Parte parte : calculo.partes()) {
            estoque.alterarSaldo(Estoque.AlteracaoDeSaldo.de(parte.loteId, -parte.quantidade, "sale", vendedor.toString())
                .comObservacao("Venda #" + venda.getNumero()).comOrigem("sale", venda.getId().toString()));
        }
    }

    private void lancarNoFinanceiro(VendaEntity venda, CalculoDaVenda calculo, ClienteService.ClienteDaVenda cliente, UUID vendedor) {
        VendaPagamentoEntity pagamento = venda.getPagamentos().getFirst();
        financeiro.registrarVenda(new Financeiro.VendaNoFinanceiro(venda.getId().toString(), venda.getNumero().toString(),
            pagamento.getId().toString(), pagamento.getForma(), calculo.total(), pagamento.getParcelas(),
            venda.getVendidaEm().toInstant(), cliente == null ? null : cliente.id(), vendedor.toString()));
    }

    private void auditarDesconto(VendaEntity venda, UUID vendedor) {
        Map<String, Object> registro = new LinkedHashMap<>();
        registro.put("saleNumber", venda.getNumero());
        registro.put("approvedBy", vendedor.toString());
        registro.put("itemDiscount", venda.getDescontoNosItens());
        registro.put("saleDiscount", venda.getDescontoNaVenda());
        auditoria.registrar(vendedor, "sale_discount", "sale", venda.getId().toString(), null, registro);
    }

    private static VendaRegistradaResponse resposta(VendaEntity venda) {
        VendaPagamentoEntity pagamento = venda.getPagamentos().getFirst();
        return new VendaRegistradaResponse(venda.getId().toString(), venda.getNumero(), venda.getNomeDoCliente(), venda.getCpfDoCliente(),
            venda.getSubtotal(), venda.getDescontoDeCampanhas(), venda.getDescontoTotal(), venda.getTotal(), pagamento.getForma(),
            pagamento.getValorRecebido(), pagamento.getTroco(), venda.getVendidaEm().toInstant(), "pending");
    }
}
