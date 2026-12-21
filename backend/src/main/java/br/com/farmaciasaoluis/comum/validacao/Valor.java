package br.com.farmaciasaoluis.comum.validacao;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

/**
 * Valor decimal (preço, custo, percentual) entre min e max. Vazio passa: use junto com @NotNull se for obrigatório.
 * Um texto que não é número (ex.: "abc") também é recusado, com a mesma mensagem.
 */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = Valor.Validador.class)
public @interface Valor {

    double min() default 0;

    double max() default 100_000_000;

    String message();

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validador implements ConstraintValidator<Valor, Double> {
        private double min;
        private double max;

        @Override
        public void initialize(Valor regra) {
            min = regra.min();
            max = regra.max();
        }

        @Override
        public boolean isValid(Double valor, ConstraintValidatorContext contexto) {
            return valor == null || (Double.isFinite(valor) && valor >= min && valor <= max);
        }
    }
}
