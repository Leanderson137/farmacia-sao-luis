package br.com.farmaciasaoluis.configuracoes.empresa.dto;

import java.util.Locale;
import java.util.Objects;

import org.hibernate.validator.constraints.Range;

import br.com.farmaciasaoluis.comum.util.Textos;
import br.com.farmaciasaoluis.comum.validacao.Cnpj;
import br.com.farmaciasaoluis.comum.validacao.Digitos;
import br.com.farmaciasaoluis.comum.validacao.UmDe;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Dados da farmácia (o formulário inteiro). UF vazia fica CE; ambiente da NFC-e, homologação; série e número, 1. */
public record EmpresaRequest(
    @Digitos(value = 14, message = "O CNPJ deve ter 14 dígitos.")
    @Cnpj
    String cnpj,

    @Size(max = 200, message = "A razão social deve ter no máximo 200 caracteres.")
    String legalName,

    @Size(max = 200, message = "O nome fantasia deve ter no máximo 200 caracteres.")
    String tradeName,

    @Size(max = 30, message = "A inscrição estadual deve ter no máximo 30 caracteres.")
    String stateRegistration,

    @Size(max = 30, message = "A inscrição municipal deve ter no máximo 30 caracteres.")
    String municipalRegistration,

    @Size(max = 200, message = "O logradouro deve ter no máximo 200 caracteres.")
    String addressStreet,

    @Size(max = 20, message = "O número deve ter no máximo 20 caracteres.")
    String addressNumber,

    @Size(max = 100, message = "O bairro deve ter no máximo 100 caracteres.")
    String addressDistrict,

    @Size(max = 100, message = "A cidade deve ter no máximo 100 caracteres.")
    String city,

    @Digitos(value = 7, message = "O código IBGE do município deve ter 7 dígitos.")
    String cityIbgeCode,

    @Size(max = 2, message = "A UF deve ter no máximo 2 caracteres.")
    String uf,

    @Digitos(value = 8, message = "O CEP deve ter 8 dígitos.")
    String zipCode,

    @Size(max = 30, message = "O telefone deve ter no máximo 30 caracteres.")
    String phone,

    @UmDe(value = {"simples_nacional", "simples_excesso", "regime_normal"}, message = "O regime tributário é inválido.")
    String taxRegime,

    @Size(max = 30, message = "A AFE deve ter no máximo 30 caracteres.")
    String afeNumber,

    @Size(max = 120, message = "O responsável técnico deve ter no máximo 120 caracteres.")
    String technicalResponsibleName,

    @Size(max = 30, message = "O CRF deve ter no máximo 30 caracteres.")
    String technicalResponsibleCrf,

    @UmDe(value = {"homologacao", "producao"}, message = "O ambiente da NFC-e é inválido.")
    String nfceEnvironment,

    @NotNull(message = "Informe a série da NFC-e.")
    @Range(min = 1, max = 999, message = "A série da NFC-e deve ser um número inteiro entre 1 e 999.")
    Integer nfceSeries,

    @NotNull(message = "Informe o próximo número da NFC-e.")
    @Range(min = 1, max = 999_999_999, message = "O próximo número da NFC-e deve ser um número inteiro entre 1 e 999.999.999.")
    Integer nfceNextNumber,

    @Size(max = 10, message = "O identificador do CSC deve ter no máximo 10 caracteres.")
    String nfceCscId) {

    public EmpresaRequest {
        cnpj = Textos.somenteNumeros(cnpj);
        cityIbgeCode = Textos.somenteNumeros(cityIbgeCode);
        zipCode = Textos.somenteNumeros(zipCode);
        nfceEnvironment = Objects.requireNonNullElse(nfceEnvironment, "homologacao");
        nfceSeries = Objects.requireNonNullElse(nfceSeries, 1);
        nfceNextNumber = Objects.requireNonNullElse(nfceNextNumber, 1);
    }

    /** A UF em maiúsculas (vazia = CE). */
    public String ufOuPadrao() {
        return (uf == null ? "CE" : uf).toUpperCase(Locale.ROOT);
    }
}
