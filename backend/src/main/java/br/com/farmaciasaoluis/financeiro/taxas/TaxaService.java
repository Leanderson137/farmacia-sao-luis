package br.com.farmaciasaoluis.financeiro.taxas;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.auditoria.AuditoriaService;
import br.com.farmaciasaoluis.financeiro.taxas.dto.TaxaResponse;
import br.com.farmaciasaoluis.financeiro.taxas.dto.TaxasRequest;

/** Taxas e prazos de recebimento de cada forma de pagamento (maquininha, Pix...). */
@Service
class TaxaService {

    private final TaxaRepository repository;
    private final AuditoriaService auditoria;

    TaxaService(TaxaRepository repository, AuditoriaService auditoria) {
        this.repository = repository;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    List<TaxaResponse> listar() {
        return repository.listar();
    }

    @Transactional
    List<TaxaResponse> atualizar(TaxasRequest dados, UUID usuarioId) {
        for (TaxasRequest.Taxa taxa : dados.settings()) {
            repository.findById(taxa.method()).ifPresent(atual -> {
                atual.setTaxaPercentual(BigDecimal.valueOf(taxa.feePercent()));
                atual.setPrazoDeRecebimentoDias(taxa.settlementDays());
            });
        }
        repository.flush();
        auditoria.registrar(usuarioId, "update", "payment_settings", null, null, dados.settings());
        return listar();
    }
}
