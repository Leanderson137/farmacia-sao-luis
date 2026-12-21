package br.com.farmaciasaoluis.comum.validacao;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import br.com.farmaciasaoluis.comum.util.Textos;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

/**
 * Código numérico com quantidade fixa de dígitos (NCM, CEST, CNPJ, CPF). Pontos, traços e barras são ignorados.
 * Vazio passa: use junto com @NotBlank se for obrigatório.
 */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = Digitos.Validador.class)
public @interface Digitos {

    int value();

    String message();

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};


    class Validador implements ConstraintValidator<Digitos, String> {
        private int quantidade;

        @Override
        public void initialize(Digitos regra) {
            quantidade = regra.value();
        }

        @Override
        public boolean isValid(String valor, ConstraintValidatorContext contexto) {
            String numeros = Textos.somenteNumeros(valor);
            return numeros == null || numeros.length() == quantidade;
        }
    }
}
