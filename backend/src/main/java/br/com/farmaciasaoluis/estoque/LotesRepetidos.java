package br.com.farmaciasaoluis.estoque;

import java.util.Map;

import org.springframework.stereotype.Component;

import br.com.farmaciasaoluis.comum.erro.RegistrosRepetidos;

/** O que não pode se repetir nos lotes. */
@Component
class LotesRepetidos implements RegistrosRepetidos {

    @Override
    public Map<String, String> mensagens() {
        return Map.of(
            "lots_product_number_unique", "Este produto já tem um lote com este número.");
    }
}
