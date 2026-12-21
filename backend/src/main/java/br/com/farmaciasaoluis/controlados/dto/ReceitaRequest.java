package br.com.farmaciasaoluis.controlados.dto;

import java.util.Locale;

import org.hibernate.validator.constraints.Range;

import br.com.farmaciasaoluis.comum.util.Datas;
import br.com.farmaciasaoluis.comum.validacao.DataValida;
import br.com.farmaciasaoluis.comum.validacao.NaoFutura;
import br.com.farmaciasaoluis.comum.validacao.UmDe;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Dados da receita retida, preenchidos no caixa quando a venda tem medicamento controlado. */
public record ReceitaRequest(
    @NotBlank(message = "Informe a UF do conselho do prescritor.")
    @Size(max = 2, message = "A UF do conselho do prescritor deve ter no máximo 2 caracteres.")
    @Pattern(regexp = "^[A-Z]{2}$", message = "Informe a UF do conselho com 2 letras.")
    String prescriberUf,

    @NotNull(message = "Informe a data da receita.")
    @DataValida(campo = "A data da receita")
    @NaoFutura(message = "A data da receita não pode ser futura.")
    String issueDate,

    @NotNull(message = "Selecione o tipo de receita.")
    @UmDe(value = {"notificacao_a", "notificacao_b1", "notificacao_b2", "controle_especial", "notificacao_retinoide",
        "notificacao_talidomida", "antimicrobiano"}, message = "O tipo de receita é inválido.")
    String prescriptionType,

    @Size(max = 40, message = "O número da notificação deve ter no máximo 40 caracteres.")
    String prescriptionNumber,

    @NotBlank(message = "Informe o nome do prescritor.")
    @Size(max = 120, message = "O nome do prescritor deve ter no máximo 120 caracteres.")
    String prescriberName,

    @NotNull(message = "Selecione o conselho do prescritor.")
    @UmDe(value = {"CRM", "CRO", "CRMV", "COREN", "OUTRO"}, message = "O conselho do prescritor é inválido.")
    String prescriberCouncil,

    @NotBlank(message = "Informe o número do conselho.")
    @Size(max = 20, message = "O número do conselho deve ter no máximo 20 caracteres.")
    String prescriberCouncilNumber,

    @NotBlank(message = "Informe o nome do paciente.")
    @Size(max = 120, message = "O nome do paciente deve ter no máximo 120 caracteres.")
    String patientName,

    @Size(max = 30, message = "O documento do paciente deve ter no máximo 30 caracteres.")
    String patientDocument,

    @Range(min = 0, max = 130, message = "A idade do paciente deve ser um número inteiro entre 0 e 130.")
    Integer patientAge,

    @UmDe(value = {"F", "M"}, message = "O sexo do paciente é inválido.")
    String patientSex,

    @NotBlank(message = "Informe o nome do comprador.")
    @Size(max = 120, message = "O nome do comprador deve ter no máximo 120 caracteres.")
    String buyerName,

    @NotNull(message = "Selecione o tipo de documento do comprador.")
    @UmDe(value = {"RG", "CPF", "CNH", "PASSAPORTE", "OUTRO"}, message = "O tipo de documento do comprador é inválido.")
    String buyerDocumentType,

    @NotBlank(message = "Informe o documento do comprador.")
    @Size(max = 30, message = "O documento do comprador deve ter no máximo 30 caracteres.")
    String buyerDocument,

    @Size(max = 20, message = "O órgão emissor deve ter no máximo 20 caracteres.")
    String buyerDocumentIssuer,

    @Size(max = 200, message = "O endereço do comprador deve ter no máximo 200 caracteres.")
    String buyerAddress,

    @Size(max = 20, message = "O telefone do comprador deve ter no máximo 20 caracteres.")
    String buyerPhone,

    @Size(max = 300, message = "A observação deve ter no máximo 300 caracteres.")
    String notes) {

    public ReceitaRequest {
        prescriberUf = prescriberUf == null ? null : prescriberUf.toUpperCase(Locale.ROOT);
        issueDate = Datas.dia(issueDate);
    }
}
