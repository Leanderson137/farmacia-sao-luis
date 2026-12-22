package br.com.farmaciasaoluis.financeiro;

import java.util.Map;

import org.springframework.stereotype.Component;

import br.com.farmaciasaoluis.comum.erro.RegistrosRepetidos;

/** O que não pode se repetir no financeiro. */
@Component
class ContasRepetidas implements RegistrosRepetidos {

    @Override
    public Map<String, String> mensagens() {
        return Map.of(
            "financial_accounts_name_key", "Já existe uma conta com este nome.",
            "chart_of_accounts_code_key", "Já existe uma categoria com este código.");
    }
}
