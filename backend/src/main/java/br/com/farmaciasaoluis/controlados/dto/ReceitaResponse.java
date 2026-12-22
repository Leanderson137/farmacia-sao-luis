package br.com.farmaciasaoluis.controlados.dto;

import java.time.Instant;

import org.jspecify.annotations.Nullable;

import com.fasterxml.jackson.annotation.JsonRawValue;
import io.swagger.v3.oas.annotations.media.Schema;

/** Receita retida, com a venda e os itens controlados vendidos (items: lista em JSON). */
public record ReceitaResponse(
    String id,
    String saleNumber,
    Instant soldAt,
    String saleStatus,
    String prescriptionType,
    @Nullable String prescriptionNumber,
    String issueDate,
    String prescriberName,
    String prescriberCouncil,
    String prescriberCouncilNumber,
    String prescriberUf,
    String patientName,
    String buyerName,
    String buyerDocumentType,
    String buyerDocument,
    String registeredByName,
    @JsonRawValue @Schema(implementation = Medicamento[].class) @Nullable String items) {

    /** Um medicamento controlado da venda. O banco já monta a lista em JSON (campo items). */
    public record Medicamento(String productName, String lotNumber, Integer quantity) {
    }
}
