package br.com.farmaciasaoluis.estoque.lotes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.auditoria.AuditoriaService;
import br.com.farmaciasaoluis.comum.erro.ApiException;
import br.com.farmaciasaoluis.comum.web.MensagemResponse;
import br.com.farmaciasaoluis.estoque.Estoque;
import br.com.farmaciasaoluis.estoque.lotes.dto.DescarteRequest;
import br.com.farmaciasaoluis.estoque.lotes.dto.LoteRequest;
import br.com.farmaciasaoluis.estoque.lotes.dto.LoteResponse;

/** Lotes: correção de dados (número, datas, custo) e descarte. */
@Service
class LoteService {

    private final LoteRepository repository;
    private final Estoque estoque;
    private final AuditoriaService auditoria;

    LoteService(LoteRepository repository, Estoque estoque, AuditoriaService auditoria) {
        this.repository = repository;
        this.estoque = estoque;
        this.auditoria = auditoria;
    }

    /** Corrige os dados do lote. A situação de validade volta a ser calculada (menos de lote descartado). */
    @Transactional
    LoteResponse corrigir(String id, LoteRequest dados, UUID usuarioId) {
        LoteEntity lote = repository.buscarParaAlterar(UUID.fromString(id)).orElseThrow(() -> new ApiException("Lote não encontrado.", 404));
        Map<String, Object> antes = valores(lote);
        lote.setNumero(dados.lotNumber());
        lote.setFabricacao(dados.manufactureDate() == null ? null : LocalDate.parse(dados.manufactureDate()));
        lote.setValidade(LocalDate.parse(dados.expirationDate()));
        lote.setCustoUnitario(BigDecimal.valueOf(dados.unitCost()));
        if (!"discarded".equals(lote.getStatus())) lote.setStatus("active");
        repository.saveAndFlush(lote);
        LoteResponse corrigido = new LoteResponse(id, dados.lotNumber(), dados.manufactureDate(), dados.expirationDate(), dados.unitCost());
        Map<String, Object> depois = new LinkedHashMap<>();
        depois.put("lotNumber", corrigido.lotNumber());
        depois.put("manufactureDate", corrigido.manufactureDate());
        depois.put("expirationDate", corrigido.expirationDate());
        depois.put("unitCost", corrigido.unitCost());
        auditoria.registrar(usuarioId, "update", "lot", id, antes, depois);
        return corrigido;
    }

    private static Map<String, Object> valores(LoteEntity lote) {
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("lotNumber", lote.getNumero());
        v.put("manufactureDate", lote.getFabricacao() == null ? null : lote.getFabricacao().toString());
        v.put("expirationDate", lote.getValidade().toString());
        v.put("unitCost", lote.getCustoUnitario().doubleValue());
        return v;
    }

    /** Baixa todo o saldo restante do lote como perda e marca o lote como descartado. */
    @Transactional
    MensagemResponse descartar(String id, DescarteRequest dados, UUID usuarioId) {
        String motivo = dados.lossReason() != null ? dados.lossReason() : "vencimento";
        LoteEntity lote = repository.buscarParaAlterar(UUID.fromString(id)).orElseThrow(() -> new ApiException("Lote não encontrado.", 404));
        int quantidade = lote.getQuantidade();
        if (quantidade == 0) {
            lote.setStatus("discarded");
            repository.saveAndFlush(lote);
        } else {
            estoque.applyStockChange(Estoque.StockChange.of(id, -quantidade, "loss", usuarioId.toString()).lossReason(motivo)
                .reason(dados.reason() != null ? dados.reason() : "Descarte do lote").ref("discard", null));
        }
        Map<String, Object> registro = new LinkedHashMap<>();
        registro.put("quantity", quantidade);
        registro.put("lossReason", motivo);
        registro.put("reason", dados.reason());
        auditoria.registrar(usuarioId, "discard", "lot", id, null, registro);
        return new MensagemResponse("Lote descartado e saldo baixado como perda.");
    }
}
