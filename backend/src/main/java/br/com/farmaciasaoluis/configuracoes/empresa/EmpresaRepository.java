package br.com.farmaciasaoluis.configuracoes.empresa;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.NativeQuery;

import br.com.farmaciasaoluis.configuracoes.empresa.dto.EmpresaResponse;

interface EmpresaRepository extends JpaRepository<EmpresaEntity, Short> {

    @NativeQuery("""
        SELECT legal_name AS "legalName", trade_name AS "tradeName", cnpj, state_registration AS "stateRegistration",
          municipal_registration AS "municipalRegistration", address_street AS "addressStreet",
          address_number AS "addressNumber", address_district AS "addressDistrict", city, city_ibge_code AS "cityIbgeCode",
          uf::text AS uf, zip_code AS "zipCode", phone, tax_regime AS "taxRegime", afe_number AS "afeNumber",
          technical_responsible_name AS "technicalResponsibleName", technical_responsible_crf AS "technicalResponsibleCrf",
          nfce_environment AS "nfceEnvironment", nfce_series AS "nfceSeries", nfce_next_number AS "nfceNextNumber",
          nfce_csc_id AS "nfceCscId", fiscal_provider AS "fiscalProvider", updated_at AS "updatedAt"
        FROM company_settings WHERE id = 1""")
    EmpresaResponse buscar();
}
