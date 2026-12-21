package br.com.farmaciasaoluis.comum.validacao;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import br.com.farmaciasaoluis.comum.util.Datas;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

/** Data (AAAA-MM-DD) que não pode ser depois de hoje. Vazio ou fora do formato passa (fica com as outras regras). */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = NaoFutura.Validador.class)
public @interface NaoFutura {

    String message();

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validador implements ConstraintValidator<NaoFutura, String> {
        @Override
        public boolean isValid(String valor, ConstraintValidatorContext contexto) {
            return valor == null || !valor.matches("^\\d{4}-\\d{2}-\\d{2}$") || valor.compareTo(Datas.hojeUtc()) <= 0;
        }
    }
}
