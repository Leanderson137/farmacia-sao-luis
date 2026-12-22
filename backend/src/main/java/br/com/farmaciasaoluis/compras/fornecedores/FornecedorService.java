package br.com.farmaciasaoluis.compras.fornecedores;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.auditoria.AuditoriaService;
import br.com.farmaciasaoluis.compras.fornecedores.dto.FornecedorFiltro;
import br.com.farmaciasaoluis.compras.fornecedores.dto.FornecedorRequest;
import br.com.farmaciasaoluis.compras.fornecedores.dto.FornecedorResponse;
import br.com.farmaciasaoluis.comum.erro.NaoEncontradoException;

/** Cadastro de fornecedores (CNPJ validado, prazos de entrega e de pagamento). */
@Service
public class FornecedorService {

    private final FornecedorRepository repository;
    private final AuditoriaService auditoria;

    FornecedorService(FornecedorRepository repository, AuditoriaService auditoria) {
        this.repository = repository;
        this.auditoria = auditoria;
    }

    /** Busca por nome ou CNPJ; só os ativos, a menos que peça active=all. */
    @Transactional(readOnly = true)
    List<FornecedorResponse> listar(FornecedorFiltro filtro) {
        String busca = filtro.search();
        String texto = busca == null ? null : "%" + busca.toLowerCase(Locale.ROOT) + "%";
        String numeros = busca == null ? null : busca.replaceAll("\\D", "");
        return repository.listar(texto, numeros == null || numeros.isEmpty() ? "-" : numeros, !"all".equals(filtro.active()));
    }

    @Transactional(readOnly = true)
    FornecedorResponse buscar(String id) {
        return repository.buscar(id).orElseThrow(() -> new NaoEncontradoException("Fornecedor não encontrado."));
    }

    @Transactional
    FornecedorResponse cadastrar(FornecedorRequest dados, UUID usuarioId) {
        FornecedorEntity fornecedor = new FornecedorEntity();
        aplicar(dados, fornecedor);
        String id = repository.saveAndFlush(fornecedor).getId().toString();
        auditoria.registrar(usuarioId, "create", "supplier", id, null, valores(dados));
        return buscar(id);
    }

    @Transactional
    FornecedorResponse atualizar(String id, FornecedorRequest dados, UUID usuarioId) {
        FornecedorEntity fornecedor = repository.findById(UUID.fromString(id))
            .orElseThrow(() -> new NaoEncontradoException("Fornecedor não encontrado."));
        aplicar(dados, fornecedor);
        repository.saveAndFlush(fornecedor);
        auditoria.registrar(usuarioId, "update", "supplier", id, null, valores(dados));
        return buscar(id);
    }

    /** Nome e prazo de pagamento de um fornecedor ativo (para as notas de entrada). */
    public record FornecedorAtivo(String nome, int prazoDePagamentoDias) {
    }

    @Transactional(readOnly = true)
    public Optional<FornecedorAtivo> ativo(String id) {
        return repository.findById(UUID.fromString(id)).filter(FornecedorEntity::getAtivo)
            .map(f -> new FornecedorAtivo(f.getNomeFantasia() != null ? f.getNomeFantasia() : f.getRazaoSocial(), f.getPrazoDePagamentoDias()));
    }

    private static void aplicar(FornecedorRequest d, FornecedorEntity f) {
        f.setCnpj(d.cnpj());
        f.setRazaoSocial(d.legalName());
        f.setNomeFantasia(d.tradeName());
        f.setInscricaoEstadual(d.stateRegistration());
        f.setTelefone(d.phone());
        f.setEmail(d.email());
        f.setContato(d.contactName());
        f.setPrazoDeEntregaDias(d.leadTimeDays());
        f.setPrazoDePagamentoDias(d.paymentTermsDays());
        f.setObservacao(d.notes());
        f.setAtivo(d.active());
    }

    /** Os dados como ficam na auditoria. */
    private static Map<String, Object> valores(FornecedorRequest d) {
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("cnpj", d.cnpj());
        v.put("legalName", d.legalName());
        v.put("tradeName", d.tradeName());
        v.put("stateRegistration", d.stateRegistration());
        v.put("phone", d.phone());
        v.put("email", d.email());
        v.put("contactName", d.contactName());
        v.put("leadTimeDays", d.leadTimeDays());
        v.put("paymentTermsDays", d.paymentTermsDays());
        v.put("notes", d.notes());
        v.put("active", d.active());
        return v;
    }
}
