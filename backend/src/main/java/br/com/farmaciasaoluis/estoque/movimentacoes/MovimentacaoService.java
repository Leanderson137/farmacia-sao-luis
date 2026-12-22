package br.com.farmaciasaoluis.estoque.movimentacoes;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.auditoria.AuditoriaService;
import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.estoque.Estoque;
import br.com.farmaciasaoluis.estoque.movimentacoes.dto.MovimentacaoFiltro;
import br.com.farmaciasaoluis.estoque.movimentacoes.dto.MovimentacaoRegistradaResponse;
import br.com.farmaciasaoluis.estoque.movimentacoes.dto.MovimentacaoRequest;
import br.com.farmaciasaoluis.estoque.movimentacoes.dto.MovimentacaoResponse;

/** Histórico de movimentações e movimentações manuais (perda e ajuste de saldo). */
@Service
class MovimentacaoService {

    private final MovimentacaoRepository repository;
    private final Estoque estoque;
    private final AuditoriaService auditoria;

    MovimentacaoService(MovimentacaoRepository repository, Estoque estoque, AuditoriaService auditoria) {
        this.repository = repository;
        this.estoque = estoque;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    List<MovimentacaoResponse> listar(MovimentacaoFiltro f) {
        return repository.listar(f.productId(), f.lotId(), f.type(), Datas.dia(f.start()), Datas.dia(f.end()), Objects.requireNonNullElse(f.limit(), 500));
    }

    /**
     * Perda: baixa a quantidade informada, com o motivo.
     * Ajuste: o saldo do lote passa a ser a nova quantidade, e a diferença fica registrada.
     */
    @Transactional
    MovimentacaoRegistradaResponse registrar(MovimentacaoRequest dados, UUID usuarioId) {
        long diferenca;
        if ("adjustment".equals(dados.type())) {
            if (dados.newQuantity() == null) throw new ApiException("Informe a nova quantidade.");
            if (dados.reason() == null) throw new ApiException("Informe o motivo do ajuste.");
            Estoque.LoteTravado lote = estoque.travarLote(dados.lotId());
            diferenca = dados.newQuantity() - lote.quantidade();
            if (diferenca == 0) throw new ApiException("A nova quantidade é igual ao saldo atual do lote.");
        } else {
            if (dados.quantity() == null) throw new ApiException("Informe a quantidade.");
            diferenca = -dados.quantity();
        }
        String motivo = null;
        if ("loss".equals(dados.type())) {
            if (dados.lossReason() == null) throw new ApiException("Selecione o motivo da perda.");
            motivo = dados.lossReason();
        }
        Estoque.SaldoAlterado feita = estoque.alterarSaldo(new Estoque.AlteracaoDeSaldo(dados.lotId(), diferenca, dados.type(),
            usuarioId.toString(), dados.reason(), motivo, "manual", null, null));
        Map<String, Object> registro = new LinkedHashMap<>();
        registro.put("delta", diferenca);
        registro.put("balanceAfter", feita.saldoDepois());
        registro.put("lossReason", motivo);
        registro.put("reason", dados.reason());
        auditoria.registrar(usuarioId, "movement_" + dados.type(), "lot", dados.lotId(), null, registro);
        return new MovimentacaoRegistradaResponse(feita.movimentacaoId(), diferenca, feita.saldoDepois());
    }
}
