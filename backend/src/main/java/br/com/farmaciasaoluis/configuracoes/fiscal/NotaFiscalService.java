package br.com.farmaciasaoluis.configuracoes.fiscal;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.configuracoes.fiscal.dto.NotaFiscalFiltro;
import br.com.farmaciasaoluis.configuracoes.fiscal.dto.NotasFiscaisResponse;

/** Fila de notas fiscais (NFC-e) das vendas: ficam pendentes até haver um emissor fiscal integrado. */
@Service
public class NotaFiscalService {

    private final NotaFiscalRepository repository;

    NotaFiscalService(NotaFiscalRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    NotasFiscaisResponse listar(NotaFiscalFiltro filtro) {
        return new NotasFiscaisResponse(!"nao_configurado".equals(repository.emissor()), repository.totaisPorStatus(),
            repository.listar(filtro.status(), Datas.dia(filtro.start()), Datas.dia(filtro.end())));
    }

    /** Coloca a NFC-e da venda na fila (pendente). */
    @Transactional
    public void colocarNaFila(String vendaId) {
        NotaFiscalEntity nota = new NotaFiscalEntity();
        nota.setVendaId(UUID.fromString(vendaId));
        repository.saveAndFlush(nota);
    }

    /** Venda cancelada: a nota ainda não emitida deixa de ser necessária; a emitida precisa ser cancelada na SEFAZ. */
    @Transactional
    public void dispensar(String vendaId) {
        for (NotaFiscalEntity nota : repository.findByVendaId(UUID.fromString(vendaId))) {
            boolean emitida = "authorized".equals(nota.getStatus());
            if (!emitida) nota.setStatus("not_required");
            nota.setMensagem(emitida ? "Venda cancelada: cancelar a NFC-e na SEFAZ." : "Venda cancelada antes da emissão.");
        }
        repository.flush();
    }
}
