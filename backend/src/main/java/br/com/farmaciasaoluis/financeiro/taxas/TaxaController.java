package br.com.farmaciasaoluis.financeiro.taxas;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.farmaciasaoluis.comum.operador.Operador;
import br.com.farmaciasaoluis.financeiro.taxas.dto.TaxaResponse;
import br.com.farmaciasaoluis.financeiro.taxas.dto.TaxasRequest;
import jakarta.validation.Valid;

/** Taxas das formas de pagamento (/api/finance/payment-settings). */
@RestController
@RequestMapping("/api/finance/payment-settings")
class TaxaController {

    private final TaxaService taxas;
    private final Operador operador;

    TaxaController(TaxaService taxas, Operador operador) {
        this.taxas = taxas;
        this.operador = operador;
    }

    @GetMapping
    List<TaxaResponse> listar() {
        return taxas.listar();
    }

    @PutMapping
    List<TaxaResponse> atualizar(@Valid @RequestBody TaxasRequest dados) {
        return taxas.atualizar(dados, operador.usuarioId());
    }
}
