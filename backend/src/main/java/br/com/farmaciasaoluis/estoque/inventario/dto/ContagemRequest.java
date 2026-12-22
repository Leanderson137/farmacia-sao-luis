package br.com.farmaciasaoluis.estoque.inventario.dto;

import java.util.List;

import org.hibernate.validator.constraints.Range;

import br.com.farmaciasaoluis.comum.validacao.Formatos;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Contagens do inventário. Para incluir um lote encontrado que não estava na lista, envie lotId sem itemId. */
public record ContagemRequest(
    @NotNull(message = "Informe a contagem de pelo menos um lote.")
    @Size(min = 1, max = 5000, message = "Informe a contagem de pelo menos um lote.")
    List<@Valid Item> items) {

    public record Item(
        @Range(min = 0, max = 10_000_000, message = "A quantidade contada deve ser um número inteiro entre 0 e 10.000.000.")
        Integer countedQuantity,

        @Pattern(regexp = Formatos.UUID, message = "O item é inválido.")
        String itemId,

        @Pattern(regexp = Formatos.UUID, message = "O lote é inválido.")
        String lotId) {
    }
}
