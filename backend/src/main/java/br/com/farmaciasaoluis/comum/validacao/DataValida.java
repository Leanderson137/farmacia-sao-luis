package br.com.farmaciasaoluis.comum.validacao;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import br.com.farmaciasaoluis.comum.util.Datas;
import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

/**
 * Data no formato AAAA-MM-DD (o que vier depois do dia, como a hora, é ignorado). Vazio passa.
 * Mensagens: "{campo} está em formato inválido." e "{campo} não é uma data válida." (ex.: 31 de fevereiro).
 */
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = DataValida.Validador.class)
public @interface DataValida {

    /** Nome do campo com letra maiúscula, ex.: "A validade". */
    String campo();

    String message() default "";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};


    class Validador implements ConstraintValidator<DataValida, String> {
        private String campo;

        @Override
        public void initialize(DataValida regra) {
            campo = regra.campo();
        }

        @Override
        public boolean isValid(String valor, ConstraintValidatorContext contexto) {
            String dia = Datas.dia(valor);
            if (dia == null) return true;
            String mensagem = null;
            if (!dia.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
                mensagem = campo + " está em formato inválido.";
            } else {
                try {
                    LocalDate.parse(dia);
                } catch (DateTimeParseException e) {
                    mensagem = campo + " não é uma data válida.";
                }
            }
            if (mensagem == null) return true;
            contexto.disableDefaultConstraintViolation();
            contexto.buildConstraintViolationWithTemplate(mensagem.replace("{", "\\{")).addConstraintViolation();
            return false;
        }
    }
}
