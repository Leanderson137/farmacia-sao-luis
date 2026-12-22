package br.com.farmaciasaoluis.vendas.devolucoes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.auditoria.AuditoriaService;
import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.erro.ConflitoException;
import br.com.farmaciasaoluis.comum.erro.NaoEncontradoException;
import br.com.farmaciasaoluis.comum.util.Dinheiro;
import br.com.farmaciasaoluis.configuracoes.NotasFiscais;
import br.com.farmaciasaoluis.estoque.Estoque;
import br.com.farmaciasaoluis.financeiro.Financeiro;
import br.com.farmaciasaoluis.vendas.devolucoes.dto.DevolucaoRequest;
import br.com.farmaciasaoluis.vendas.devolucoes.dto.DevolucaoResponse;
import br.com.farmaciasaoluis.vendas.venda.VendaEntity;
import br.com.farmaciasaoluis.vendas.venda.VendaItemEntity;
import br.com.farmaciasaoluis.vendas.venda.VendaRepository;

/**
 * Cancelamento (venda inteira) ou devolução (itens).
 * Estoque: itens com restock voltam ao lote de origem; os demais ficam como perda.
 * Financeiro: reembolso em dinheiro sai do caixa da loja; Pix sai da conta bancária;
 * estorno de cartão abate as contas a receber em aberto da venda.
 */
@Service
class DevolucaoService {

    /** Um item a devolver, já ligado ao item da venda. */
    private record Pedido(String itemDaVendaId, Integer quantidade, boolean voltaAoEstoque) {
    }

    private final DevolucaoRepository repository;
    private final VendaRepository vendas;
    private final Estoque estoque;
    private final Financeiro financeiro;
    private final NotasFiscais notasFiscais;
    private final AuditoriaService auditoria;

    DevolucaoService(DevolucaoRepository repository, VendaRepository vendas, Estoque estoque, Financeiro financeiro,
                     NotasFiscais notasFiscais, AuditoriaService auditoria) {
        this.repository = repository;
        this.vendas = vendas;
        this.estoque = estoque;
        this.financeiro = financeiro;
        this.notasFiscais = notasFiscais;
        this.auditoria = auditoria;
    }

    @Transactional
    DevolucaoResponse registrar(String vendaId, DevolucaoRequest dados, UUID usuarioId) {
        boolean cancelamento = "cancellation".equals(dados.kind());
        VendaEntity venda = vendas.buscarParaAlterar(UUID.fromString(vendaId)).orElseThrow(() -> new NaoEncontradoException("Venda não encontrada."));
        if ("cancelled".equals(venda.getStatus()) || "returned".equals(venda.getStatus())) {
            throw new ConflitoException("Esta venda já foi totalmente cancelada ou devolvida.");
        }
        List<VendaItemEntity> itens = venda.getItens();

        List<Pedido> pedidos = new ArrayList<>();
        if (cancelamento) {
            if (itens.stream().anyMatch(item -> item.getQuantidadeDevolvida() > 0)) {
                throw new ConflitoException("Esta venda já tem devolução parcial. Use a devolução para os itens restantes.");
            }
            boolean tudoVolta = !Boolean.FALSE.equals(dados.restockAll());
            for (VendaItemEntity item : itens) pedidos.add(new Pedido(item.getId().toString(), item.getQuantidade(), tudoVolta));
        } else {
            if (dados.items() == null || dados.items().isEmpty() || dados.items().size() > 500) {
                throw new ApiException("Escolha pelo menos um item para devolver.");
            }
            for (DevolucaoRequest.Item item : dados.items()) {
                if (item == null) throw new ApiException("Um dos itens não pertence a esta venda.");
                pedidos.add(new Pedido(item.saleItemId(), item.quantity(), Boolean.TRUE.equals(item.restock())));
            }
        }

        DevolucaoEntity devolucao = new DevolucaoEntity();
        devolucao.setVendaId(venda.getId());
        devolucao.setTipo(dados.kind());
        devolucao.setMotivo(dados.reason());
        devolucao.setFormaDeReembolso(dados.refundMethod());
        devolucao.setCriadaPor(usuarioId);
        repository.saveAndFlush(devolucao);
        String devolucaoId = devolucao.getId().toString();
        String numeroDaVenda = venda.getNumero().toString();

        long reembolso = 0;
        BigDecimal custoDevolvido = BigDecimal.ZERO;
        for (Pedido pedido : pedidos) {
            VendaItemEntity item = itens.stream().filter(i -> i.getId().toString().equals(pedido.itemDaVendaId())).findFirst()
                .orElseThrow(() -> new ApiException("Um dos itens não pertence a esta venda."));
            Integer quantidade = pedido.quantidade();
            if (quantidade == null) throw new ApiException("Informe a quantidade devolvida.");
            if (quantidade < 1) throw new ApiException("A quantidade devolvida deve ser um número inteiro entre 1 e 1000000000.");
            int vendida = item.getQuantidade();
            int jaDevolvida = item.getQuantidadeDevolvida();
            if (quantidade > vendida - jaDevolvida) {
                throw new ApiException("A quantidade devolvida é maior que a quantidade disponível para devolução.");
            }
            boolean volta = pedido.voltaAoEstoque() && !estoque.vencidoOuDescartado(item.getLoteId().toString());
            long linha = Dinheiro.centavos(item.getTotalDaLinha());
            long jaReembolsado = Dinheiro.proporcao(linha, jaDevolvida, vendida);
            long valor = quantidade == vendida - jaDevolvida ? linha - jaReembolsado : Dinheiro.proporcao(linha, quantidade, vendida);
            reembolso += valor;
            item.setQuantidadeDevolvida(jaDevolvida + quantidade);
            DevolucaoItemEntity devolvido = new DevolucaoItemEntity();
            devolvido.setDevolucao(devolucao);
            devolvido.setItemDaVendaId(item.getId());
            devolvido.setQuantidade(quantidade);
            devolvido.setValor(Dinheiro.reais(valor));
            devolvido.setVoltouAoEstoque(volta);
            devolucao.getItens().add(devolvido);
            if (volta) {
                custoDevolvido = custoDevolvido.add(Dinheiro.vezes(item.getCustoUnitario(), quantidade));
                estoque.alterarSaldo(Estoque.AlteracaoDeSaldo.de(item.getLoteId().toString(), quantidade, "sale_return", usuarioId.toString())
                    .comObservacao((cancelamento ? "Cancelamento" : "Devolução") + " da venda #" + numeroDaVenda).comOrigem("sale_return", devolucaoId));
            }
        }

        boolean tudoDevolvido = itens.stream().allMatch(i -> i.getQuantidadeDevolvida().equals(i.getQuantidade()));
        String situacao = cancelamento ? "cancelled" : tudoDevolvido ? "returned" : "partially_returned";
        venda.setStatus(situacao);
        if (cancelamento) {
            venda.setCanceladaPor(usuarioId);
            venda.setCanceladaEm(OffsetDateTime.now());
            venda.setMotivoDoCancelamento(dados.reason());
        }
        vendas.saveAndFlush(venda);

        financeiro.registrarReembolso(vendaId, numeroDaVenda, devolucaoId, dados.refundMethod(), reembolso, usuarioId.toString());
        devolucao.setValorReembolsado(Dinheiro.reais(reembolso));
        devolucao.setCustoDevolvido(Dinheiro.custo(custoDevolvido));
        repository.saveAndFlush(devolucao);
        if (cancelamento) notasFiscais.dispensar(vendaId);

        Map<String, Object> registro = new LinkedHashMap<>();
        registro.put("saleNumber", venda.getNumero());
        registro.put("returnNumber", devolucao.getNumero());
        registro.put("reason", dados.reason());
        registro.put("refundMethod", dados.refundMethod());
        registro.put("refund", Dinheiro.reais(reembolso));
        auditoria.registrar(usuarioId, cancelamento ? "sale_cancel" : "sale_return", "sale", vendaId, null, registro);
        return new DevolucaoResponse(devolucao.getNumero(), situacao, Dinheiro.reais(reembolso));
    }
}
