package br.com.farmaciasaoluis.configuracoes.empresa.dto;

import java.time.Instant;

/** Dados da farmácia. */
public record EmpresaResponse(
    String legalName,
    String tradeName,
    String cnpj,
    String stateRegistration,
    String municipalRegistration,
    String addressStreet,
    String addressNumber,
    String addressDistrict,
    String city,
    String cityIbgeCode,
    String uf,
    String zipCode,
    String phone,
    String taxRegime,
    String afeNumber,
    String technicalResponsibleName,
    String technicalResponsibleCrf,
    String nfceEnvironment,
    Integer nfceSeries,
    Integer nfceNextNumber,
    String nfceCscId,
    String fiscalProvider,
    Instant updatedAt) {
}
