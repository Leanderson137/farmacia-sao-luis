package br.com.farmaciasaoluis.configuracoes.empresa.dto;

import java.time.Instant;

import org.jspecify.annotations.Nullable;

/** Dados da farmácia. */
public record EmpresaResponse(
    @Nullable String legalName,
    @Nullable String tradeName,
    @Nullable String cnpj,
    @Nullable String stateRegistration,
    @Nullable String municipalRegistration,
    @Nullable String addressStreet,
    @Nullable String addressNumber,
    @Nullable String addressDistrict,
    @Nullable String city,
    @Nullable String cityIbgeCode,
    @Nullable String uf,
    @Nullable String zipCode,
    @Nullable String phone,
    @Nullable String taxRegime,
    @Nullable String afeNumber,
    @Nullable String technicalResponsibleName,
    @Nullable String technicalResponsibleCrf,
    String nfceEnvironment,
    Integer nfceSeries,
    Integer nfceNextNumber,
    @Nullable String nfceCscId,
    String fiscalProvider,
    Instant updatedAt) {
}
