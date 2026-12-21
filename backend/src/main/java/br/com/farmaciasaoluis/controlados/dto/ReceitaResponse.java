package br.com.farmaciasaoluis.controlados.dto;

import java.time.Instant;

import com.fasterxml.jackson.annotation.JsonRawValue;

/** Receita retida, com a venda e os itens controlados vendidos (items: lista em JSON). */
public record ReceitaResponse(
    String id,
    String saleNumber,
    Instant soldAt,
    String saleStatus,
    String prescriptionType,
    String prescriptionNumber,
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
    @JsonRawValue String items) {
}
