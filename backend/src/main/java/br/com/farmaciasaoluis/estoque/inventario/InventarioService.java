package br.com.farmaciasaoluis.estoque.inventario;

import java.time.OffsetDateTime;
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
import br.com.farmaciasaoluis.estoque.Estoque;
import br.com.farmaciasaoluis.estoque.inventario.dto.ContagemRequest;
import br.com.farmaciasaoluis.estoque.inventario.dto.EncerramentoRequest;
import br.com.farmaciasaoluis.estoque.inventario.dto.InventarioDetalheResponse;
import br.com.farmaciasaoluis.estoque.inventario.dto.InventarioRequest;
import br.com.farmaciasaoluis.estoque.inventario.dto.InventarioResponse;

/** Inventário: fotografa o saldo dos lotes, recebe as contagens e ajusta as diferenças ao encerrar. */
@Service
class InventarioService {

    private final InventarioRepository repository;
    private final Estoque estoque;
    private final AuditoriaService auditoria;

    InventarioService(InventarioRepository repository, Estoque estoque, AuditoriaService auditoria) {
        this.repository = repository;
        this.estoque = estoque;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    List<InventarioResponse> listar() {
        return repository.listar();
    }

    @Transactional(readOnly = true)
    InventarioDetalheResponse buscar(String id) {
        InventarioResponse inventario = repository.buscar(id).orElseThrow(() -> new NaoEncontradoException("Inventário não encontrado."));
        return new InventarioDetalheResponse(inventario, repository.itens(id));
    }

    /** Abre um inventário tirando uma fotografia do saldo dos lotes (todos ou de uma categoria). Só um aberto por vez. */
    @Transactional
    InventarioDetalheResponse abrir(InventarioRequest dados, UUID usuarioId) {
        if (repository.existsByStatus("open")) {
            throw new ConflitoException("Já existe um inventário aberto. Feche ou cancele antes de abrir outro.");
        }
        InventarioEntity inventario = new InventarioEntity();
        inventario.setDescricao(dados.description());
        inventario.setCategoriaId(dados.categoryId() == null ? null : UUID.fromString(dados.categoryId()));
        inventario.setAbertoPor(usuarioId);
        UUID id = repository.saveAndFlush(inventario).getId();
        int itens = repository.fotografarLotes(id, dados.categoryId());
        if (itens == 0) throw new ApiException("Não há lotes com saldo para inventariar.");
        Map<String, Object> registro = new LinkedHashMap<>();
        registro.put("description", dados.description());
        registro.put("categoryId", dados.categoryId());
        registro.put("items", itens);
        auditoria.registrar(usuarioId, "create", "inventory_count", id.toString(), null, registro);
        return buscar(id.toString());
    }

    /** Grava as contagens. Um lote sem itemId (encontrado na prateleira e fora da lista) entra no inventário. */
    @Transactional
    InventarioDetalheResponse gravarContagens(String id, ContagemRequest dados, UUID usuarioId) {
        InventarioEntity inventario = aberto(id);
        for (ContagemRequest.Item item : dados.items()) {
            if (item.itemId() != null) {
                repository.gravarContagem(item.itemId(), inventario.getId(), item.countedQuantity());
            } else {
                if (item.lotId() == null) throw new ApiException("Selecione o lote.");
                repository.incluirLoteContado(inventario.getId(), item.lotId(), item.countedQuantity());
            }
        }
        auditoria.registrar(usuarioId, "count", "inventory_count", id, null, Map.of("entries", dados.items().size()));
        return buscar(id);
    }

    /**
     * Encerra o inventário e ajusta os lotes. A diferença (contado − saldo na abertura) é aplicada
     * sobre o saldo atual, para não desfazer vendas feitas durante a contagem.
     * Itens não contados são ignorados, a menos que zeroUncounted = true.
     */
    @Transactional
    InventarioDetalheResponse encerrar(String id, EncerramentoRequest dados, UUID usuarioId) {
        boolean zerarNaoContados = Boolean.TRUE.equals(dados.zeroUncounted());
        InventarioEntity inventario = aberto(id);
        if (zerarNaoContados) repository.zerarNaoContados(inventario.getId());
        List<InventarioRepository.Diferenca> diferencas = repository.diferencas(inventario.getId());
        for (InventarioRepository.Diferenca item : diferencas) {
            int saldo = estoque.travarLote(item.lotId()).quantidade();
            long ajuste = Math.max(item.difference(), -saldo);
            if (ajuste == 0) continue;
            estoque.alterarSaldo(Estoque.AlteracaoDeSaldo.de(item.lotId(), ajuste, "inventory", usuarioId.toString())
                .comObservacao("Inventário #" + inventario.getNumero()).comOrigem("inventory_count", id));
        }
        inventario.setStatus("closed");
        inventario.setEncerradoPor(usuarioId);
        inventario.setEncerradoEm(OffsetDateTime.now());
        repository.saveAndFlush(inventario);
        Map<String, Object> registro = new LinkedHashMap<>();
        registro.put("adjustedLots", diferencas.size());
        registro.put("zeroUncounted", zerarNaoContados);
        auditoria.registrar(usuarioId, "close", "inventory_count", id, null, registro);
        return buscar(id);
    }

    @Transactional
    InventarioDetalheResponse cancelar(String id, UUID usuarioId) {
        InventarioEntity inventario = repository.buscarParaAlterar(UUID.fromString(id))
            .filter(i -> "open".equals(i.getStatus()))
            .orElseThrow(() -> new ConflitoException("Só é possível cancelar inventários abertos."));
        inventario.setStatus("cancelled");
        inventario.setEncerradoPor(usuarioId);
        inventario.setEncerradoEm(OffsetDateTime.now());
        repository.saveAndFlush(inventario);
        auditoria.registrar(usuarioId, "cancel", "inventory_count", id);
        return buscar(id);
    }

    /** O inventário travado, se ainda estiver aberto. */
    private InventarioEntity aberto(String id) {
        InventarioEntity inventario = repository.buscarParaAlterar(UUID.fromString(id))
            .orElseThrow(() -> new NaoEncontradoException("Inventário não encontrado."));
        if (!"open".equals(inventario.getStatus())) throw new ConflitoException("Este inventário já foi encerrado.");
        return inventario;
    }
}
