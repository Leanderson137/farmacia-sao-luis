package br.com.farmaciasaoluis.compras;

import java.util.Map;

import org.springframework.stereotype.Component;

import br.com.farmaciasaoluis.comum.erro.RegistrosRepetidos;

/** O que não pode se repetir em compras. */
@Component
class ComprasRepetidas implements RegistrosRepetidos {

    @Override
    public Map<String, String> mensagens() {
        return Map.of(
            "suppliers_cnpj_unique", "Já existe um fornecedor com este CNPJ.",
            "goods_receipts_invoice_unique", "Esta nota já foi lançada para este fornecedor.",
            "goods_receipts_key_unique", "Já existe uma nota lançada com esta chave de acesso.");
    }
}
