package br.com.farmaciasaoluis.produtos.cadastro.dto;

import java.math.BigDecimal;
import java.util.Objects;

import org.hibernate.validator.constraints.Range;

import br.com.farmaciasaoluis.comum.util.Dinheiro;
import br.com.farmaciasaoluis.comum.util.Textos;
import br.com.farmaciasaoluis.comum.validacao.Digitos;
import br.com.farmaciasaoluis.comum.validacao.Formatos;
import br.com.farmaciasaoluis.comum.validacao.UmDe;
import br.com.farmaciasaoluis.comum.validacao.Valor;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Formulário do produto (cadastrar e alterar). Os campos são conferidos nesta ordem, e o primeiro erro é o que aparece.
 * Campos vazios recebem o padrão: unidade "UN", estoque mínimo 0, 30 dias de alerta e ativo.
 * Produto de lista controlada sempre exige e retém receita.
 */
public record ProdutoRequest(
    @NotBlank(message = "Informe o nome do produto.")
    @Size(max = 200, message = "O nome do produto deve ter no máximo 200 caracteres.")
    String name,

    @Size(max = 200, message = "O princípio ativo deve ter no máximo 200 caracteres.")
    String activeIngredient,

    @Size(max = 80, message = "A concentração deve ter no máximo 80 caracteres.")
    String concentration,

    @Size(max = 120, message = "A apresentação deve ter no máximo 120 caracteres.")
    String presentation,

    @Size(max = 120, message = "O fabricante deve ter no máximo 120 caracteres.")
    String manufacturer,

    @Size(max = 20, message = "O registro na ANVISA deve ter no máximo 20 caracteres.")
    String anvisaRegistration,

    @Size(max = 14, message = "O código de barras deve ter no máximo 14 caracteres.")
    @Pattern(regexp = "^\\d{8,14}$", message = "O código de barras deve ter de 8 a 14 números.")
    String barcode,

    @Size(max = 60, message = "O SKU deve ter no máximo 60 caracteres.")
    String sku,

    @NotNull(message = "Selecione a categoria.")
    @Pattern(regexp = Formatos.UUID, message = "A categoria é inválida.")
    String categoryId,

    @Size(max = 6, message = "A unidade deve ter no máximo 6 caracteres.")
    String unitOfMeasure,

    @NotNull(message = "Informe o preço de venda.")
    @Valor(message = "O preço de venda deve estar entre 0 e 100.000.000.")
    BigDecimal salePrice,

    @Valor(message = "O PMC deve estar entre 0 e 100.000.000.")
    BigDecimal pmc,

    @NotNull(message = "Informe o estoque mínimo.")
    @Range(min = 0, max = 1_000_000, message = "O estoque mínimo deve ser um número inteiro entre 0 e 1.000.000.")
    Integer minimumStock,

    @NotNull(message = "Informe os dias de alerta de validade.")
    @Range(min = 1, max = 730, message = "Os dias de alerta de validade deve ser um número inteiro entre 1 e 730.")
    Integer alertDaysBeforeExpiry,

    @UmDe(value = {"referencia", "generico", "similar", "nao_medicamento"}, message = "O tipo de medicamento é inválido.")
    String drugType,

    @UmDe(value = {"sem_tarja", "vermelha", "preta"}, message = "A tarja é inválida.")
    String tarja,

    @UmDe(value = {"A1", "A2", "A3", "B1", "B2", "C1", "C2", "C3", "C4", "C5", "ANTIMICROBIANO"}, message = "A lista de controle é inválida.")
    String controlList,

    Boolean requiresPrescription,

    Boolean retainsPrescription,

    @Digitos(value = 8, message = "O NCM deve ter 8 dígitos.")
    String ncm,

    @Digitos(value = 7, message = "O CEST deve ter 7 dígitos.")
    String cest,

    @Range(min = 0, max = 8, message = "A origem da mercadoria deve ser um número inteiro entre 0 e 8.")
    Integer taxOrigin,

    Boolean active) {

    public ProdutoRequest {
        unitOfMeasure = Objects.requireNonNullElse(unitOfMeasure, "UN");
        salePrice = Dinheiro.valor(salePrice);
        pmc = Dinheiro.valor(pmc);
        minimumStock = Objects.requireNonNullElse(minimumStock, 0);
        alertDaysBeforeExpiry = Objects.requireNonNullElse(alertDaysBeforeExpiry, 30);
        ncm = Textos.somenteNumeros(ncm);
        cest = Textos.somenteNumeros(cest);
        boolean controlado = controlList != null;
        requiresPrescription = controlado || Boolean.TRUE.equals(requiresPrescription);
        retainsPrescription = controlado || Boolean.TRUE.equals(retainsPrescription);
        active = Objects.requireNonNullElse(active, true);
    }
}
