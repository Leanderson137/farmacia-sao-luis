package br.com.farmaciasaoluis.configuracoes.empresa;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.farmaciasaoluis.auditoria.AuditoriaService;
import br.com.farmaciasaoluis.configuracoes.empresa.dto.EmpresaRequest;
import br.com.farmaciasaoluis.configuracoes.empresa.dto.EmpresaResponse;

/** Dados da farmácia: razão social, endereço, responsável técnico e configuração da NFC-e. */
@Service
class EmpresaService {

    private final EmpresaRepository repository;
    private final AuditoriaService auditoria;

    EmpresaService(EmpresaRepository repository, AuditoriaService auditoria) {
        this.repository = repository;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    EmpresaResponse buscar() {
        return repository.buscar();
    }

    @Transactional
    EmpresaResponse atualizar(EmpresaRequest d, UUID usuarioId) {
        EmpresaResponse antes = repository.buscar();
        EmpresaEntity empresa = repository.findById(EmpresaEntity.ID).orElseGet(EmpresaEntity::new);
        empresa.setRazaoSocial(d.legalName());
        empresa.setNomeFantasia(d.tradeName());
        empresa.setCnpj(d.cnpj());
        empresa.setInscricaoEstadual(d.stateRegistration());
        empresa.setInscricaoMunicipal(d.municipalRegistration());
        empresa.setLogradouro(d.addressStreet());
        empresa.setNumero(d.addressNumber());
        empresa.setBairro(d.addressDistrict());
        empresa.setCidade(d.city());
        empresa.setCodigoIbgeDaCidade(d.cityIbgeCode());
        empresa.setUf(d.ufOuPadrao());
        empresa.setCep(d.zipCode());
        empresa.setTelefone(d.phone());
        empresa.setRegimeTributario(d.taxRegime());
        empresa.setAfe(d.afeNumber());
        empresa.setResponsavelTecnico(d.technicalResponsibleName());
        empresa.setCrfDoResponsavel(d.technicalResponsibleCrf());
        empresa.setAmbienteDaNfce(d.nfceEnvironment());
        empresa.setSerieDaNfce(d.nfceSeries());
        empresa.setProximoNumeroDaNfce(d.nfceNextNumber());
        empresa.setIdDoCsc(d.nfceCscId());
        repository.saveAndFlush(empresa);
        auditoria.registrar(usuarioId, "update", "company_settings", "1", antes, colunas(d));
        return repository.buscar();
    }

    /** Os valores gravados, pelo nome da coluna (é assim que ficam na auditoria). */
    private static Map<String, Object> colunas(EmpresaRequest d) {
        Map<String, Object> v = new LinkedHashMap<>();
        v.put("legal_name", d.legalName());
        v.put("trade_name", d.tradeName());
        v.put("cnpj", d.cnpj());
        v.put("state_registration", d.stateRegistration());
        v.put("municipal_registration", d.municipalRegistration());
        v.put("address_street", d.addressStreet());
        v.put("address_number", d.addressNumber());
        v.put("address_district", d.addressDistrict());
        v.put("city", d.city());
        v.put("city_ibge_code", d.cityIbgeCode());
        v.put("uf", d.ufOuPadrao());
        v.put("zip_code", d.zipCode());
        v.put("phone", d.phone());
        v.put("tax_regime", d.taxRegime());
        v.put("afe_number", d.afeNumber());
        v.put("technical_responsible_name", d.technicalResponsibleName());
        v.put("technical_responsible_crf", d.technicalResponsibleCrf());
        v.put("nfce_environment", d.nfceEnvironment());
        v.put("nfce_series", d.nfceSeries());
        v.put("nfce_next_number", d.nfceNextNumber());
        v.put("nfce_csc_id", d.nfceCscId());
        return v;
    }
}
