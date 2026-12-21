package br.com.farmaciasaoluis.financeiro.contas;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.auditoria.AuditoriaService;
import br.com.farmaciasaoluis.financeiro.contas.dto.ContaFinanceiraCriadaResponse;
import br.com.farmaciasaoluis.financeiro.contas.dto.ContaFinanceiraRequest;
import br.com.farmaciasaoluis.financeiro.contas.dto.ContaFinanceiraResponse;

/** Contas financeiras: caixa da loja, banco e maquininha. */
@Service
class ContaFinanceiraService {

    private final ContaFinanceiraRepository repository;
    private final AuditoriaService auditoria;

    ContaFinanceiraService(ContaFinanceiraRepository repository, AuditoriaService auditoria) {
        this.repository = repository;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    List<ContaFinanceiraResponse> listar() {
        return repository.listar();
    }

    @Transactional
    ContaFinanceiraCriadaResponse cadastrar(ContaFinanceiraRequest dados, UUID usuarioId) {
        ContaFinanceiraEntity conta = new ContaFinanceiraEntity();
        conta.setNome(dados.name());
        conta.setTipo(dados.kind());
        conta.setSaldoInicial(BigDecimal.valueOf(dados.openingBalance()));
        String id = repository.saveAndFlush(conta).getId().toString();
        Map<String, Object> registro = new LinkedHashMap<>();
        registro.put("name", dados.name());
        registro.put("kind", dados.kind());
        registro.put("openingBalance", dados.openingBalance());
        auditoria.registrar(usuarioId, "create", "financial_account", id, null, registro);
        return new ContaFinanceiraCriadaResponse(id, dados.name(), dados.kind(), dados.openingBalance());
    }
}
