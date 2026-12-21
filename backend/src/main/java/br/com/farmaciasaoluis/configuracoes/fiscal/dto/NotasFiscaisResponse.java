package br.com.farmaciasaoluis.configuracoes.fiscal.dto;

import java.util.List;

/** A fila de NFC-e: se há emissor configurado, quantas há em cada situação e as notas. */
public record NotasFiscaisResponse(Boolean providerConfigured, List<Total> summary, List<NotaFiscalResponse> documents) {

    public record Total(String status, Integer count) {
    }
}
