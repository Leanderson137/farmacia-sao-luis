package br.com.farmaciasaoluis.comum.erro;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import org.postgresql.util.PSQLException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import br.com.farmaciasaoluis.comum.validacao.MensagemDoCampo;
import br.com.farmaciasaoluis.comum.validacao.OrdemDosCampos;
import tools.jackson.core.JacksonException;

/** Transforma erros em respostas {"message": "..."} com o código HTTP certo. */
@RestControllerAdvice
public class TratadorDeErros {

    private static final Logger log = LoggerFactory.getLogger(TratadorDeErros.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Map<String, String>> api(ApiException error) {
        return message(error.status(), error.getMessage());
    }

    /** Dados que não passaram nas validações do Request (@NotBlank, @Size...): devolve a primeira, na ordem dos campos. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> invalid(MethodArgumentNotValidException error) {
        Class<?> tipo = error.getParameter().getParameterType();
        List<FieldError> campos = new ArrayList<>(error.getBindingResult().getFieldErrors());
        campos.sort(Comparator.comparing((FieldError campo) -> OrdemDosCampos.posicao(tipo, campo.getField()), OrdemDosCampos::comparar)
            .thenComparing(campo -> OrdemDosCampos.lugarDaRegra(OrdemDosCampos.componente(tipo, campo.getField()), campo.getCode())));
        String mensagem = !campos.isEmpty() ? mensagem(tipo, campos.get(0))
            : error.getBindingResult().getGlobalErrors().stream().map(ObjectError::getDefaultMessage).findFirst().orElse("Os dados informados são inválidos.");
        return message(400, mensagem);
    }

    /** A mensagem do erro; valor que nem deu para converter (ex.: "abc" num número) usa a mensagem da regra do campo. */
    private static String mensagem(Class<?> tipo, FieldError campo) {
        if (campo.isBindingFailure()) {
            String daRegra = MensagemDoCampo.doCampo(OrdemDosCampos.componente(tipo, campo.getField()));
            if (daRegra != null) return daRegra;
            return "Os dados informados são inválidos.";
        }
        return campo.getDefaultMessage();
    }

    /** Parâmetros da URL validados no controller (ex.: um id que não é UUID). */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<Map<String, String>> invalidParameter(HandlerMethodValidationException error) {
        List<ParameterValidationResult> resultados = new ArrayList<>(error.getParameterValidationResults());
        resultados.sort(Comparator.comparingInt(resultado -> resultado.getMethodParameter().getParameterIndex()));
        for (ParameterValidationResult resultado : resultados) {
            if (resultado instanceof ParameterErrors erros && erros.hasFieldErrors()) {
                Class<?> tipo = resultado.getMethodParameter().getParameterType();
                List<FieldError> campos = new ArrayList<>(erros.getFieldErrors());
                campos.sort(Comparator.comparing((FieldError campo) -> OrdemDosCampos.posicao(tipo, campo.getField()), OrdemDosCampos::comparar)
                    .thenComparing(campo -> OrdemDosCampos.lugarDaRegra(OrdemDosCampos.componente(tipo, campo.getField()), campo.getCode())));
                return message(400, mensagem(tipo, campos.get(0)));
            }
            for (MessageSourceResolvable erro : resultado.getResolvableErrors()) {
                if (erro.getDefaultMessage() != null) return message(400, erro.getDefaultMessage());
            }
        }
        return message(400, "Os dados informados são inválidos.");
    }

    /**
     * JSON que não deu para ler. Quando o problema é um campo com valor do tipo errado (ex.: "abc" na quantidade),
     * responde a mesma mensagem que a regra do campo daria (ex.: "A quantidade deve ser um número inteiro entre 1 e 100000.").
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> unreadable(HttpMessageNotReadableException error) {
        String mensagem = error.getCause() instanceof JacksonException leitura ? MensagemDoCampo.de(leitura) : null;
        return message(400, mensagem != null ? mensagem : "Os dados informados são inválidos.");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>> typeMismatch(MethodArgumentTypeMismatchException error) {
        return message(400, "Os dados informados são inválidos.");
    }

    @ExceptionHandler({NoResourceFoundException.class, HttpRequestMethodNotSupportedException.class})
    public ResponseEntity<Map<String, String>> notFound(Exception error) {
        return message(404, "Rota não encontrada.");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> other(Exception error) {
        SQLException sql = sqlCause(error);
        if (sql != null) {
            String state = sql.getSQLState();
            if ("23505".equals(state)) return message(409, "Já existe um registro com esses dados.");
            if ("23503".equals(state)) return message(409, "Este registro está relacionado a outros dados e não pode ser removido.");
            if ("22P02".equals(state) || "23514".equals(state) || "23502".equals(state)) {
                return message(400, "Os dados informados são inválidos.");
            }
            if (sql instanceof PSQLException psql && psql.getServerErrorMessage() != null) {
                log.error("Erro no banco: {}", psql.getServerErrorMessage().getMessage(), error);
                return message(500, psql.getServerErrorMessage().getMessage());
            }
        }
        log.error("Erro interno", error);
        return message(500, error.getMessage() == null ? "Erro interno no servidor." : error.getMessage());
    }

    private static SQLException sqlCause(Throwable error) {
        Throwable current = error;
        while (current != null) {
            if (current instanceof SQLException sql) return sql;
            current = current.getCause();
        }
        return null;
    }

    private static ResponseEntity<Map<String, String>> message(int status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }
}
