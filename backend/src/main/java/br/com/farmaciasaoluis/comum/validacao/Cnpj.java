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
 * Dígitos verificadores do CNPJ. Só confere quando já tem 14 números (a quantidade fica com @Digitos).
 * Vazio passa: use junto com @NotNull se for obrigatório.
 */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = Cnpj.Validador.class)
public @interface Cnpj {

    String message() default "O CNPJ informado é inválido.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validador implements ConstraintValidator<Cnpj, String> {
        @Override
        public boolean isValid(String cnpj, ConstraintValidatorContext contexto) {
            if (cnpj == null || !cnpj.matches("^\\d{14}$")) return true;
            if (cnpj.matches("^(\\d)\\1{13}$")) return false;
            int primeiro = digito(cnpj.substring(0, 12), new int[] {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2});
            int segundo = digito(cnpj.substring(0, 13), new int[] {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2});
            return primeiro == cnpj.charAt(12) - '0' && segundo == cnpj.charAt(13) - '0';
        }

        private static int digito(String base, int[] pesos) {
            int soma = 0;
            for (int i = 0; i < base.length(); i++) soma += (base.charAt(i) - '0') * pesos[i];
            int resto = soma % 11;
            return resto < 2 ? 0 : 11 - resto;
        }
    }
}
