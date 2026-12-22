package br.com.farmaciasaoluis.vendas.venda;

import java.math.BigDecimal;
import java.text.Collator;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.auditoria.AuditoriaService;
import br.com.farmaciasaoluis.clientes.ClienteService;
import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.comum.util.Dinheiro;
import br.com.farmaciasaoluis.comum.validacao.Validacao;
import br.com.farmaciasaoluis.configuracoes.NotasFiscais;
import br.com.farmaciasaoluis.controlados.ControladosService;
import br.com.farmaciasaoluis.estoque.Estoque;
import br.com.farmaciasaoluis.financeiro.Financeiro;
import br.com.farmaciasaoluis.produtos.Produtos;
import br.com.farmaciasaoluis.vendas.campanhas.CampanhaService;
import br.com.farmaciasaoluis.vendas.venda.dto.ComprovanteResponse;
import br.com.farmaciasaoluis.vendas.venda.dto.VendaFiltro;
import br.com.farmaciasaoluis.vendas.venda.dto.VendaRegistradaResponse;
import br.com.farmaciasaoluis.vendas.venda.dto.VendaRequest;
import br.com.farmaciasaoluis.vendas.venda.dto.VendaResumoResponse;

/**
 * Venda no caixa (PDV) e o histórico de vendas.
 *
 * <p>Registrar uma venda: baixa o estoque por FEFO (o lote que vence antes sai primeiro) com o custo de cada lote,
 * aplica campanhas e descontos, guarda a receita retida, lança no financeiro e coloca a NFC-e na fila.
 */
@Service
class VendaService {

    private final VendaRepository repository;
    private final Produtos produtos;
    private final ClienteService clientes;
    private final CampanhaService campanhas;
    private final Estoque estoque;
    private final Financeiro financeiro;
    private final ControladosService controlados;
    private final NotasFiscais notasFiscais;
    private final AuditoriaService auditoria;
    private final Validacao validacao;

    VendaService(VendaRepository repository, Produtos produtos, ClienteService clientes, CampanhaService campanhas, Estoque estoque,
                 Financeiro financeiro, ControladosService controlados, NotasFiscais notasFiscais, AuditoriaService auditoria,
                 Validacao validacao) {
        this.repository = repository;
        this.produtos = produtos;
        this.clientes = clientes;
        this.campanhas = campanhas;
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
        ComprovanteResponse.Venda venda = repository.porNumero(numero).orElseThrow(() -> new ApiException("Venda não encontrada.", 404));
        String id = venda.id();
        return new ComprovanteResponse(venda, repository.itens(id), repository.pagamentos(id), repository.devolucoes(id),
            repository.receita(id).orElse(null));
    }

    // ------------------------------------------------------------------ caixa

    /** Um produto pedido no carrinho: quantidade somada, desconto e o que a tela esperava (campanha e preço). */
    private static final class Pedido {
        long quantidade;
        BigDecimal desconto;
        String campanha;
        BigDecimal precoEsperado;
    }

    /** Parte de um produto que sai de um lote (FEFO), com preço, custo e os descontos rateados (em centavos). */
    private static final class Parte {
        String produtoId;
        String loteId;
        long quantidade;
        long preco;
        BigDecimal custo;
        long totalDaLinha;
        String campanhaId;
        String campanhaNome;
        long descontoDaCampanha;
        long descontoDoItem;
        long descontoDaVenda;
    }

    @Transactional
    VendaRegistradaResponse registrar(VendaRequest dados, UUID vendedor) {
        String forma = dados.paymentMethod();
        boolean dinheiro = "dinheiro".equals(forma);
        boolean cartao = "debito".equals(forma) || "credito".equals(forma);
        int parcelas = "credito".equals(forma) ? dados.installments() : 1;
        Map<String, Pedido> pedidos = juntarPorProduto(dados.items());
        boolean descontoManual = dados.saleDiscountPercent().signum() > 0 || pedidos.values().stream().anyMatch(p -> p.desconto.signum() > 0);

        // Cliente identificado pelo CPF
        ClienteService.ClienteDaVenda cliente = null;
        if (dados.customerId() != null) {
            cliente = clientes.buscarParaVenda(dados.customerId())
                .orElseThrow(() -> new ApiException("Cliente não encontrado. Pesquise o CPF novamente.", 404));
        }

        // Preço, campanha e lotes (FEFO) de cada produto. Trava na mesma ordem sempre, para duas vendas não se travarem.
        List<Parte> partes = new ArrayList<>();
        List<String> retemReceita = new ArrayList<>();
        List<String> apresentaReceita = new ArrayList<>();
        List<String> ids = new ArrayList<>(pedidos.keySet());
        ids.sort(Collator.getInstance(Locale.ROOT)::compare);
        for (String produtoId : ids) {
            Pedido pedido = pedidos.get(produtoId);
            Produtos.ProdutoParaVenda produto = produtos.travarParaVenda(produtoId)
                .orElseThrow(() -> new ApiException("Um dos produtos da venda não foi encontrado.", 404));
            String nome = produto.name();
            if (!produto.active()) throw new ApiException(nome + " está desativado e não pode ser vendido.");
            if (produto.retainsPrescription() || produto.controlList() != null) retemReceita.add(nome);
            else if (produto.requiresPrescription()) apresentaReceita.add(nome);

            long preco = Dinheiro.centavos(produto.salePrice());
            if (preco <= 0) throw new ApiException("Cadastre o preço de venda de " + nome + " antes de vendê-lo.");
            if (pedido.precoEsperado != null && Dinheiro.centavos(pedido.precoEsperado) != preco) {
                throw new ApiException("O preço de " + nome + " mudou. Confira o carrinho antes de finalizar novamente.", 409);
            }

            CampanhaService.CampanhaAtiva campanha = campanhas.melhorPara(produtoId, produto.categoryId()).orElse(null);
            if (!Objects.equals(pedido.campanha, campanha == null ? null : campanha.id())) {
                throw new ApiException("As campanhas promocionais mudaram. Confira os valores antes de finalizar novamente.", 409);
            }
            long precoNaCampanha = campanha == null ? preco
                : Dinheiro.percentual(preco, BigDecimal.valueOf(100).subtract(campanha.descontoPercentual()));

            long falta = pedido.quantidade;
            for (Estoque.LoteParaVenda lote : estoque.lotesParaVenda(produtoId)) {
                if (falta == 0) break;
                long quantidade = Math.min(falta, lote.quantity());
                Parte parte = new Parte();
                parte.produtoId = produtoId;
                parte.loteId = lote.id();
                parte.quantidade = quantidade;
                parte.preco = preco;
                parte.custo = lote.unitCost();
                parte.totalDaLinha = preco * quantidade;
                parte.campanhaId = campanha != null ? campanha.id() : null;
                parte.campanhaNome = campanha != null ? campanha.nome() : null;
                parte.descontoDaCampanha = (preco - precoNaCampanha) * quantidade;
                partes.add(parte);
                falta -= quantidade;
            }
            if (falta > 0) throw new ApiException("Estoque válido insuficiente para " + nome + ".");
        }

        // Receita: retida (controlados) ou só apresentada
        if (!retemReceita.isEmpty()) {
            if (dados.prescription() == null) {
                throw new ApiException("Esta venda tem medicamento que exige retenção de receita. Preencha os dados da receita.");
            }
            validacao.conferir(dados.prescription());
        } else if (!apresentaReceita.isEmpty() && !Boolean.TRUE.equals(dados.prescriptionPresented())) {
            throw new ApiException("Confirme que a receita foi apresentada para: " + String.join(", ", apresentaReceita) + ".");
        }

        // Totais e rateio dos descontos (os centavos que sobram ficam na última parte)
        long subtotal = partes.stream().mapToLong(p -> p.totalDaLinha).sum();
        long descontoDasCampanhas = partes.stream().mapToLong(p -> p.descontoDaCampanha).sum();
        for (Map.Entry<String, Pedido> entrada : pedidos.entrySet()) {
            Pedido pedido = entrada.getValue();
            if (pedido.desconto.signum() == 0) continue;
            List<Parte> doProduto = partes.stream().filter(p -> p.produtoId.equals(entrada.getKey())).toList();
            long liquido = doProduto.stream().mapToLong(p -> p.totalDaLinha - p.descontoDaCampanha).sum();
            if (liquido == 0) continue;
            long desconto = Dinheiro.percentual(liquido, pedido.desconto);
            long resta = desconto;
            for (int i = 0; i < doProduto.size(); i++) {
                Parte p = doProduto.get(i);
                long parteDoDesconto = i == doProduto.size() - 1 ? resta
                    : desconto * (p.totalDaLinha - p.descontoDaCampanha) / liquido;
                p.descontoDoItem = parteDoDesconto;
                resta -= parteDoDesconto;
            }
        }
        long descontoDosItens = partes.stream().mapToLong(p -> p.descontoDoItem).sum();
        long baseDoDescontoNaVenda = subtotal - descontoDasCampanhas - descontoDosItens;
        long descontoDaVenda = Dinheiro.percentual(baseDoDescontoNaVenda, dados.saleDiscountPercent());
        long descontoTotal = descontoDasCampanhas + descontoDosItens + descontoDaVenda;
        long total = subtotal - descontoTotal;
        if (descontoDaVenda > 0 && baseDoDescontoNaVenda > 0) {
            long resta = descontoDaVenda;
            for (int i = 0; i < partes.size(); i++) {
                Parte p = partes.get(i);
                long liquido = p.totalDaLinha - p.descontoDaCampanha - p.descontoDoItem;
                long parteDoDesconto = i == partes.size() - 1 ? resta : descontoDaVenda * liquido / baseDoDescontoNaVenda;
                p.descontoDaVenda = parteDoDesconto;
                resta -= parteDoDesconto;
            }
        }

        long recebido = dinheiro ? Dinheiro.centavos(dados.cashReceived()) : total;
        if (dinheiro && recebido < total) throw new ApiException("O valor recebido é menor que o total da venda.");
        long troco = dinheiro ? recebido - total : 0;
        BigDecimal custoTotal = partes.stream().map(p -> Dinheiro.vezes(p.custo, p.quantidade)).reduce(BigDecimal.ZERO, BigDecimal::add);

        // Grava a venda, os itens e o pagamento
        VendaEntity venda = new VendaEntity();
        venda.setNomeDoCliente(cliente != null ? cliente.nome() : null);
        venda.setClienteId(cliente != null ? UUID.fromString(cliente.id()) : null);
        venda.setCpfDoCliente(cliente != null ? cliente.cpf() : null);
        venda.setSubtotal(Dinheiro.reais(subtotal));
        venda.setDescontoDeCampanhas(Dinheiro.reais(descontoDasCampanhas));
        venda.setDescontoNosItens(Dinheiro.reais(descontoDosItens));
        venda.setDescontoNaVenda(Dinheiro.reais(descontoDaVenda));
        venda.setDescontoTotal(Dinheiro.reais(descontoTotal));
        venda.setTotal(Dinheiro.reais(total));
        venda.setCustoTotal(Dinheiro.custo(custoTotal));
        venda.setVendidaPor(vendedor);
        for (Parte p : partes) {
            VendaItemEntity item = new VendaItemEntity();
            item.setVenda(venda);
            item.setProdutoId(UUID.fromString(p.produtoId));
            item.setLoteId(UUID.fromString(p.loteId));
            item.setQuantidade((int) p.quantidade);
            item.setPrecoUnitario(Dinheiro.reais(p.preco));
            item.setCustoUnitario(p.custo);
            item.setCampanhaId(p.campanhaId == null ? null : UUID.fromString(p.campanhaId));
            item.setNomeDaCampanha(p.campanhaNome);
            item.setDescontoDaCampanha(Dinheiro.reais(p.descontoDaCampanha));
            item.setDescontoDoItem(Dinheiro.reais(p.descontoDoItem));
            item.setDescontoDaVenda(Dinheiro.reais(p.descontoDaVenda));
            item.setTotalDaLinha(Dinheiro.reais(p.totalDaLinha - p.descontoDaCampanha - p.descontoDoItem - p.descontoDaVenda));
            venda.getItens().add(item);
        }
        VendaPagamentoEntity pagamento = new VendaPagamentoEntity();
        pagamento.setVenda(venda);
        pagamento.setForma(forma);
        pagamento.setValor(Dinheiro.reais(total));
        pagamento.setValorRecebido(Dinheiro.reais(recebido));
        pagamento.setTroco(Dinheiro.reais(troco));
        pagamento.setParcelas((short) parcelas);
        pagamento.setBandeira(cartao ? dados.cardBrand() : null);
        pagamento.setCodigoDeAutorizacao(dinheiro ? null : dados.authorizationCode());
        pagamento.setNsu(dinheiro ? null : dados.nsu());
        venda.getPagamentos().add(pagamento);
        repository.saveAndFlush(venda);
        String vendaId = venda.getId().toString();
        String numero = venda.getNumero().toString();

        for (Parte p : partes) {
            estoque.applyStockChange(Estoque.StockChange.of(p.loteId, -p.quantidade, "sale", vendedor.toString())
                .reason("Venda #" + numero).ref("sale", vendaId));
        }
        String vendidaEm = venda.getVendidaEm().toInstant().toString();
        financeiro.registrarVenda(new Financeiro.VendaNoFinanceiro(vendaId, numero, pagamento.getId().toString(), forma, total, parcelas,
            vendidaEm, cliente != null ? cliente.id() : null, vendedor.toString()));
        if (!retemReceita.isEmpty()) controlados.registrarReceita(vendaId, dados.prescription(), vendedor);
        notasFiscais.colocarNaFila(vendaId);

        if (descontoManual) {
            Map<String, Object> registro = new LinkedHashMap<>();
            registro.put("saleNumber", venda.getNumero());
            registro.put("approvedBy", vendedor.toString());
            registro.put("itemDiscount", Dinheiro.reais(descontoDosItens));
            registro.put("saleDiscount", Dinheiro.reais(descontoDaVenda));
            auditoria.registrar(vendedor, "sale_discount", "sale", vendaId, null, registro);
        }
        return new VendaRegistradaResponse(vendaId, venda.getNumero(), venda.getNomeDoCliente(), venda.getCpfDoCliente(),
            Dinheiro.reais(subtotal), Dinheiro.reais(descontoDasCampanhas), Dinheiro.reais(descontoTotal), Dinheiro.reais(total), forma, Dinheiro.reais(recebido), Dinheiro.reais(troco),
            venda.getVendidaEm().toInstant(), "pending");
    }

    /** O mesmo produto em várias linhas soma a quantidade, mas precisa vir com o mesmo desconto, campanha e preço. */
    private static Map<String, Pedido> juntarPorProduto(List<VendaRequest.Item> itens) {
        Map<String, Pedido> pedidos = new LinkedHashMap<>();
        for (VendaRequest.Item item : itens) {
            Pedido pedido = pedidos.get(item.productId());
            if (pedido == null) {
                pedido = new Pedido();
                pedido.desconto = item.discountPercent();
                pedido.campanha = item.campaignId();
                pedido.precoEsperado = item.expectedSalePrice();
                pedidos.put(item.productId(), pedido);
            } else if (pedido.desconto.compareTo(item.discountPercent()) != 0 || !Objects.equals(pedido.campanha, item.campaignId())
                || !Objects.equals(pedido.precoEsperado, item.expectedSalePrice())) {
                throw new ApiException("O mesmo produto não pode aparecer com campanhas ou descontos diferentes na mesma venda.");
            }
            pedido.quantidade += item.quantity();
        }
        return pedidos;
    }
}
