package br.com.farmaciasaoluis.controlados;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.controlados.dto.LivroFiltro;
import br.com.farmaciasaoluis.controlados.dto.LivroMovimentoResponse;
import br.com.farmaciasaoluis.controlados.dto.LivroResponse;
import br.com.farmaciasaoluis.controlados.dto.MovimentoControladoResponse;
import br.com.farmaciasaoluis.controlados.dto.ReceitaFiltro;
import br.com.farmaciasaoluis.controlados.dto.ReceitaRequest;
import br.com.farmaciasaoluis.controlados.dto.ReceitaResponse;
import br.com.farmaciasaoluis.controlados.dto.SaldoControladoResponse;
import br.com.farmaciasaoluis.controlados.dto.SaldoInicialResponse;

/**
 * Medicamentos controlados (Portaria 344/98 e antimicrobianos): o livro de registro com saldo por produto,
 * o saldo atual por lote e as receitas retidas. registrarReceita() é usado pela área de vendas.
 */
@Service
public class ControladosService {

    private final ControladosRepository repository;

    ControladosService(ControladosRepository repository) {
        this.repository = repository;
    }

    /** Guarda a receita retida de uma venda (os dados já foram conferidos pela venda). */
    @Transactional
    public void registrarReceita(String vendaId, ReceitaRequest r, UUID usuarioId) {
        ReceitaEntity receita = new ReceitaEntity();
        receita.setVendaId(UUID.fromString(vendaId));
        receita.setTipo(r.prescriptionType());
        receita.setNumero(r.prescriptionNumber());
        receita.setEmissao(LocalDate.parse(r.issueDate()));
        receita.setPrescritor(r.prescriberName());
        receita.setConselho(r.prescriberCouncil());
        receita.setNumeroNoConselho(r.prescriberCouncilNumber());
        receita.setUfDoConselho(r.prescriberUf());
        receita.setPaciente(r.patientName());
        receita.setDocumentoDoPaciente(r.patientDocument());
        receita.setIdadeDoPaciente(r.patientAge());
        receita.setSexoDoPaciente(r.patientSex());
        receita.setComprador(r.buyerName());
        receita.setTipoDeDocumentoDoComprador(r.buyerDocumentType());
        receita.setDocumentoDoComprador(r.buyerDocument());
        receita.setOrgaoEmissor(r.buyerDocumentIssuer());
        receita.setEnderecoDoComprador(r.buyerAddress());
        receita.setTelefoneDoComprador(r.buyerPhone());
        receita.setObservacao(r.notes());
        receita.setRegistradaPor(usuarioId);
        repository.saveAndFlush(receita);
    }

    /** Livro do período, com o saldo corrido de cada produto (partindo do saldo antes do período). */
    @Transactional(readOnly = true)
    LivroResponse livro(LivroFiltro filtro) {
        String hoje = Datas.hojeUtc();
        String inicio = filtro.start() != null ? Datas.dia(filtro.start()) : hoje.substring(0, 8) + "01";
        String fim = filtro.end() != null ? Datas.dia(filtro.end()) : hoje;
        List<MovimentoControladoResponse> movimentos = repository.movimentacoes(filtro.productId(), inicio, fim);
        List<SaldoInicialResponse> iniciais = repository.saldosAntesDe(filtro.productId(), inicio);
        Map<String, Long> saldo = new HashMap<>();
        for (SaldoInicialResponse s : iniciais) saldo.put(s.productId(), (long) s.balance());
        List<LivroMovimentoResponse> linhas = new ArrayList<>();
        for (MovimentoControladoResponse m : movimentos) {
            long depois = saldo.getOrDefault(m.productId(), 0L) + m.quantityDelta();
            saldo.put(m.productId(), depois);
            linhas.add(new LivroMovimentoResponse(m, depois));
        }
        return new LivroResponse(inicio, fim, iniciais, linhas);
    }

    /** Saldo atual de controlados por produto e lote (base para o inventário do SNGPC). */
    @Transactional(readOnly = true)
    List<SaldoControladoResponse> saldos() {
        return repository.saldos();
    }

    @Transactional(readOnly = true)
    List<ReceitaResponse> receitas(ReceitaFiltro filtro) {
        String busca = filtro.search() != null ? "%" + filtro.search().toLowerCase(Locale.ROOT) + "%" : null;
        return repository.receitas(Datas.dia(filtro.start()), Datas.dia(filtro.end()), busca);
    }
}
