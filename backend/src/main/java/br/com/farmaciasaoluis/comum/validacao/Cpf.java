package br.com.farmaciasaoluis.comum.validacao;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

/** CPF válido (11 números com os dígitos verificadores certos; pontos e traço são ignorados). Vazio não passa. */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = Cpf.Validador.class)
public @interface Cpf {

    String message() default "Informe um CPF válido.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validador implements ConstraintValidator<Cpf, String> {
        @Override
        public boolean isValid(String valor, ConstraintValidatorContext contexto) {
            String cpf = valor == null ? "" : valor.replaceAll("\\D", "");
            if (!cpf.matches("^\\d{11}$") || cpf.matches("^(\\d)\\1{10}$")) return false;
            return digito(cpf, 9) == cpf.charAt(9) - '0' && digito(cpf, 10) == cpf.charAt(10) - '0';
        }

        private static int digito(String cpf, int tamanho) {
            int soma = 0;
            for (int i = 0; i < tamanho; i++) soma += (cpf.charAt(i) - '0') * (tamanho + 1 - i);
            int resto = (soma * 10) % 11;
            return resto == 10 ? 0 : resto;
        }
    }

}
