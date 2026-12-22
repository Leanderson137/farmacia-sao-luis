package br.com.farmaciasaoluis.compras.pedidos;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.auditoria.AuditoriaService;
import br.com.farmaciasaoluis.compras.pedidos.dto.PedidoCompraDetalheResponse;
import br.com.farmaciasaoluis.compras.pedidos.dto.PedidoCompraFiltro;
import br.com.farmaciasaoluis.compras.pedidos.dto.PedidoCompraRequest;
import br.com.farmaciasaoluis.compras.pedidos.dto.PedidoCompraResponse;
import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.erro.ConflitoException;
import br.com.farmaciasaoluis.comum.erro.NaoEncontradoException;
import br.com.farmaciasaoluis.comum.util.Dinheiro;

/**
 * Pedidos de compra: rascunho, enviado, recebido em parte ou todo, cancelado.
 * Os métodos públicos são usados pelas notas de entrada, ao receber ou estornar mercadoria de um pedido.
 */
@Service
public class PedidoCompraService {

    private final PedidoCompraRepository repository;
    private final AuditoriaService auditoria;

    PedidoCompraService(PedidoCompraRepository repository, AuditoriaService auditoria) {
        this.repository = repository;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    List<PedidoCompraResponse> listar(PedidoCompraFiltro filtro) {
        return repository.listar(filtro.status(), filtro.supplierId());
    }

    @Transactional(readOnly = true)
    PedidoCompraDetalheResponse buscar(String id) {
        PedidoCompraResponse pedido = repository.buscar(id).orElseThrow(() -> new NaoEncontradoException("Pedido de compra não encontrado."));
        return new PedidoCompraDetalheResponse(pedido, repository.itens(id));
    }

    /** Cria o pedido (id null) ou substitui os dados e os produtos de um rascunho. */
    @Transactional
    PedidoCompraDetalheResponse salvar(String id, PedidoCompraRequest dados, UUID usuarioId) {
        if (new HashSet<>(dados.items().stream().map(PedidoCompraRequest.Item::productId).toList()).size() != dados.items().size()) {
            throw new ApiException("Cada produto deve aparecer uma única vez no pedido.");
        }
        BigDecimal total = dados.items().stream().map(item -> Dinheiro.vezes(item.unitCost(), item.quantity())).reduce(BigDecimal.ZERO, BigDecimal::add);

        PedidoCompraEntity pedido;
        if (id != null) {
            pedido = repository.buscarParaAlterar(UUID.fromString(id)).orElseThrow(() -> new NaoEncontradoException("Pedido de compra não encontrado."));
            if (!"draft".equals(pedido.getStatus())) throw new ConflitoException("Só é possível editar pedidos em rascunho.");
            pedido.getItens().clear();
            repository.flush();
        } else {
            pedido = new PedidoCompraEntity();
            pedido.setCriadoPor(usuarioId);
        }
        pedido.setFornecedorId(UUID.fromString(dados.supplierId()));
        pedido.setPrevisaoDeEntrega(dados.expectedDate() == null ? null : LocalDate.parse(dados.expectedDate()));
        pedido.setObservacao(dados.notes());
        pedido.setTotal(total);
        for (PedidoCompraRequest.Item item : dados.items()) {
            PedidoCompraItemEntity novo = new PedidoCompraItemEntity();
            novo.setPedido(pedido);
            novo.setProdutoId(UUID.fromString(item.productId()));
            novo.setQuantidade(item.quantity());
            novo.setCustoUnitario(item.unitCost());
            pedido.getItens().add(novo);
        }
        String pedidoId = repository.saveAndFlush(pedido).getId().toString();
        Map<String, Object> registro = new LinkedHashMap<>();
        registro.put("supplierId", dados.supplierId());
        registro.put("total", total);
        registro.put("items", dados.items().size());
        auditoria.registrar(usuarioId, id != null ? "update" : "create", "purchase_order", pedidoId, null, registro);
        return buscar(pedidoId);
    }

    /** Enviar (só rascunho) ou cancelar (rascunho, enviado ou recebido em parte). */
    @Transactional
    PedidoCompraDetalheResponse mudarStatus(String id, String status, UUID usuarioId) {
        PedidoCompraEntity pedido = repository.buscarParaAlterar(UUID.fromString(id))
            .orElseThrow(() -> new NaoEncontradoException("Pedido de compra não encontrado."));
        String antes = pedido.getStatus();
        boolean pode = "sent".equals(status) ? "draft".equals(antes) : List.of("draft", "sent", "partial").contains(antes);
        if (!pode) throw new ConflitoException("Não é possível mudar o pedido para este status.");
        pedido.setStatus(status);
        repository.saveAndFlush(pedido);
        auditoria.registrar(usuarioId, "order_" + status, "purchase_order", id, Map.of("status", antes), Map.of("status", status));
        return buscar(id);
    }

    // ------------------------------------------------------------------ usados pelas notas de entrada

    /** Trava o pedido que vai receber mercadoria e confere se é do fornecedor e se ainda pode receber. */
    @Transactional
    public void travarParaReceber(String pedidoId, String fornecedorId) {
        PedidoCompraEntity pedido = repository.buscarParaAlterar(UUID.fromString(pedidoId))
            .orElseThrow(() -> new NaoEncontradoException("Pedido de compra não encontrado."));
        if (!fornecedorId.equals(pedido.getFornecedorId().toString())) throw new ApiException("O pedido é de outro fornecedor.");
        if (!List.of("sent", "partial", "draft").contains(pedido.getStatus())) {
            throw new ConflitoException("Este pedido já foi recebido ou cancelado.");
        }
    }

    /**
     * Soma (ou, no estorno, subtrai) a quantidade recebida do produto no pedido e atualiza o status:
     * recebido tudo = received; algo recebido = partial; nada (depois de um estorno) = sent. Pedido cancelado continua cancelado.
     */
    @Transactional
    public void registrarRecebimento(String pedidoId, Map<String, Integer> quantidadePorProduto, boolean estorno) {
        PedidoCompraEntity pedido = repository.buscarParaAlterar(UUID.fromString(pedidoId)).orElseThrow();
        for (PedidoCompraItemEntity item : pedido.getItens()) {
            Integer quantidade = quantidadePorProduto.get(item.getProdutoId().toString());
            if (quantidade == null) continue;
            item.setQuantidadeRecebida(estorno ? Math.max(0, item.getQuantidadeRecebida() - quantidade) : item.getQuantidadeRecebida() + quantidade);
        }
        if (!"cancelled".equals(pedido.getStatus())) pedido.setStatus(estorno ? depoisDoEstorno(pedido) : depoisDeReceber(pedido));
        repository.saveAndFlush(pedido);
    }

    private static String depoisDeReceber(PedidoCompraEntity pedido) {
        return pedido.getItens().stream().allMatch(item -> item.getQuantidadeRecebida() >= item.getQuantidade()) ? "received" : "partial";
    }

    private static String depoisDoEstorno(PedidoCompraEntity pedido) {
        return pedido.getItens().stream().anyMatch(item -> item.getQuantidadeRecebida() > 0) ? "partial" : "sent";
    }
}
