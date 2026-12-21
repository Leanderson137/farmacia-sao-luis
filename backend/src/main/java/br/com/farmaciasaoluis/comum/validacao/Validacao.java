package br.com.farmaciasaoluis.comum.validacao;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Component;

import br.com.farmaciasaoluis.comum.erro.ApiException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;

/**
 * Confere um Request no meio de uma regra de negócio (ex.: os dados da receita, que só são exigidos quando a venda
 * tem medicamento controlado). Responde o primeiro erro na ordem dos campos, como a validação dos controllers.
 */
@Component
public class Validacao {

    private final Validator validator;

    Validacao(Validator validator) {
        this.validator = validator;
    }

    public void conferir(Object dados) {
        Set<ConstraintViolation<Object>> erros = validator.validate(dados);
        if (erros.isEmpty()) return;
        Class<?> tipo = dados.getClass();
        List<ConstraintViolation<Object>> ordenados = new ArrayList<>(erros);
        ordenados.sort(Comparator.comparing((ConstraintViolation<Object> erro) -> OrdemDosCampos.posicao(tipo, erro.getPropertyPath().toString()), OrdemDosCampos::comparar)
            .thenComparing(erro -> OrdemDosCampos.lugarDaRegra(OrdemDosCampos.componente(tipo, erro.getPropertyPath().toString()),
                erro.getConstraintDescriptor().getAnnotation().annotationType().getSimpleName())));
        throw new ApiException(ordenados.get(0).getMessage());
    }
}
