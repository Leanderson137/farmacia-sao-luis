package br.com.farmaciasaoluis.auditoria;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.auditoria.dto.AuditoriaFiltro;
import br.com.farmaciasaoluis.auditoria.dto.AuditoriaResponse;
import tools.jackson.databind.json.JsonMapper;

/**
 * Trilha de auditoria. É a porta de entrada desta área: todas as outras registram aqui o que foi feito
 * (cadastros, alterações de preço, cancelamentos...).
 */
@Service
public class AuditoriaService {

    private final AuditoriaRepository repository;
    private final JsonMapper json;

    AuditoriaService(AuditoriaRepository repository, JsonMapper json) {
        this.repository = repository;
        this.json = json;
    }

    /** Registra uma ação. "antes" e "depois" são gravados como JSON (podem ser null). */
    @Transactional
    public void registrar(UUID usuarioId, String acao, String entidade, String entidadeId, Object antes, Object depois) {
        AuditoriaEntity registro = new AuditoriaEntity();
        registro.setUsuarioId(usuarioId);
        registro.setAcao(acao);
        registro.setEntidade(entidade);
        registro.setEntidadeId(entidadeId);
        registro.setAntes(antes == null ? null : json.writeValueAsString(antes));
        registro.setDepois(depois == null ? null : json.writeValueAsString(depois));
        repository.save(registro);
    }

    /** Registra uma ação sem antes/depois (ex.: abrir um inventário). */
    @Transactional
    public void registrar(UUID usuarioId, String acao, String entidade, String entidadeId) {
        registrar(usuarioId, acao, entidade, entidadeId, null, null);
    }



    @Transactional(readOnly = true)
    public List<AuditoriaResponse> listar(AuditoriaFiltro filtro) {
        double pedido = filtro.limit() == null ? 200 : parse(filtro.limit());
        int limite = (int) Math.min(Math.max(Double.isNaN(pedido) ? 200 : pedido, 1), 1000);
        return repository.listar(filtro.entity(), filtro.entityId(), filtro.userId(), filtro.start(), filtro.end(), limite);
    }

    private static double parse(String texto) {
        try {
            return Double.parseDouble(texto);
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }
}
