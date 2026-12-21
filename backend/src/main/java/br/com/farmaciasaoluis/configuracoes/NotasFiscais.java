package br.com.farmaciasaoluis.configuracoes;

import org.springframework.stereotype.Service;

import br.com.farmaciasaoluis.configuracoes.fiscal.NotaFiscalService;

/** Porta de entrada das configurações para as outras áreas: a fila de NFC-e das vendas. */
@Service
public class NotasFiscais {

    private final NotaFiscalService notas;

    NotasFiscais(NotaFiscalService notas) {
        this.notas = notas;
    }

    /** Coloca a NFC-e da venda na fila (fica pendente até haver um emissor fiscal integrado). */
    public void colocarNaFila(String vendaId) {
        notas.colocarNaFila(vendaId);
    }

    /** Venda cancelada: a NFC-e deixa de ser necessária (ou precisa ser cancelada na SEFAZ, se já foi emitida). */
    public void dispensar(String vendaId) {
        notas.dispensar(vendaId);
    }
}
