package br.com.farmaciasaoluis.produtos;

import java.util.Map;

import org.springframework.stereotype.Component;

import br.com.farmaciasaoluis.comum.erro.RegistrosRepetidos;

/** O que não pode se repetir no cadastro de produtos. */
@Component
class ProdutosRepetidos implements RegistrosRepetidos {

    @Override
    public Map<String, String> mensagens() {
        return Map.of(
            "products_sku_key", "Já existe um produto com este código interno.",
            "products_barcode_unique", "Já existe um produto com este código de barras.");
    }
}
