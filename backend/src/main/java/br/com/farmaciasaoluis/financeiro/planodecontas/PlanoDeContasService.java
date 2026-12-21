package br.com.farmaciasaoluis.financeiro.planodecontas;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.auditoria.AuditoriaService;
import br.com.farmaciasaoluis.financeiro.planodecontas.dto.PlanoDeContasCriadaResponse;
import br.com.farmaciasaoluis.financeiro.planodecontas.dto.PlanoDeContasRequest;
import br.com.farmaciasaoluis.financeiro.planodecontas.dto.PlanoDeContasResponse;

/** Plano de contas: as categorias de receita e despesa, cada uma ligada a uma linha da DRE. */
@Service
class PlanoDeContasService {

    private final PlanoDeContasRepository repository;
    private final AuditoriaService auditoria;

    PlanoDeContasService(PlanoDeContasRepository repository, AuditoriaService auditoria) {
        this.repository = repository;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    List<PlanoDeContasResponse> listar() {
        return repository.listar();
    }

    @Transactional
    PlanoDeContasCriadaResponse cadastrar(PlanoDeContasRequest dados, UUID usuarioId) {
        PlanoDeContasEntity categoria = new PlanoDeContasEntity();
        categoria.setCodigo(dados.code());
        categoria.setNome(dados.name());
        categoria.setTipo(dados.kind());
        categoria.setLinhaDaDre(dados.dreGroup());
        String id = repository.saveAndFlush(categoria).getId().toString();
        PlanoDeContasCriadaResponse criada = new PlanoDeContasCriadaResponse(id, dados.code(), dados.name(), dados.kind(), dados.dreGroup());
        auditoria.registrar(usuarioId, "create", "chart_account", id, null, criada);
        return criada;
    }
}
