package br.com.farmaciasaoluis.comum.validacao;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.Set;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

/** O texto precisa ser uma das opções (ex.: forma de pagamento "cash", "pix"...). Vazio passa. */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = UmDe.Validador.class)
public @interface UmDe {

    String[] value();

    String message();

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validador implements ConstraintValidator<UmDe, String> {
        private Set<String> opcoes;

        @Override
        public void initialize(UmDe regra) {
            opcoes = Set.of(regra.value());
        }

        @Override
        public boolean isValid(String valor, ConstraintValidatorContext contexto) {
            return valor == null || opcoes.contains(valor);
        }
    }
}
