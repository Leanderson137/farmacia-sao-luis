package br.com.farmaciasaoluis.comum.erro;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import br.com.farmaciasaoluis.comum.validacao.MensagemDoCampo;
import br.com.farmaciasaoluis.comum.validacao.OrdemDosCampos;
import br.com.farmaciasaoluis.comum.web.MensagemResponse;
import tools.jackson.core.JacksonException;

/** Transforma erros em respostas {"message": "..."} com o código HTTP certo. */
@RestControllerAdvice
public class TratadorDeErros {

    private static final Logger log = LoggerFactory.getLogger(TratadorDeErros.class);
    private static final String INVALIDOS = "Os dados informados são inválidos.";
    private static final String INESPERADO = "Algo deu errado no sistema e a operação não foi concluída. Tente de novo; "
        + "se continuar, o detalhe está no registro do dia, em backend/logs.";

    private final ErrosDoBanco banco;

    TratadorDeErros(ErrosDoBanco banco) {
        this.banco = banco;
    }

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<MensagemResponse> api(ApiException error) {
        if (error.status() >= 500) log.error(error.getMessage(), error);
        return resposta(error.status(), error.getMessage());
    }

    /** Dados que não passaram nas validações do Request (@NotBlank, @Size...): devolve a primeira, na ordem dos campos. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<MensagemResponse> camposInvalidos(MethodArgumentNotValidException error) {
        Class<?> tipo = error.getParameter().getParameterType();
        List<FieldError> campos = new ArrayList<>(error.getBindingResult().getFieldErrors());
        campos.sort(Comparator.comparing((FieldError campo) -> OrdemDosCampos.posicao(tipo, campo.getField()), OrdemDosCampos::comparar)
            .thenComparing(campo -> OrdemDosCampos.lugarDaRegra(OrdemDosCampos.componente(tipo, campo.getField()), campo.getCode())));
        String mensagem = !campos.isEmpty() ? mensagem(tipo, campos.get(0))
            : error.getBindingResult().getGlobalErrors().stream().map(ObjectError::getDefaultMessage).findFirst().orElse(INVALIDOS);
        return resposta(400, mensagem);
    }

    /** A mensagem do erro; valor que nem deu para converter (ex.: "abc" num número) usa a mensagem da regra do campo. */
    private static String mensagem(Class<?> tipo, FieldError campo) {
        if (campo.isBindingFailure()) {
            String daRegra = MensagemDoCampo.doCampo(OrdemDosCampos.componente(tipo, campo.getField()));
            if (daRegra != null) return daRegra;
            return INVALIDOS;
        }
        return campo.getDefaultMessage();
    }

    /** Parâmetros da URL validados no controller (ex.: um id que não é UUID). */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<MensagemResponse> parametrosInvalidos(HandlerMethodValidationException error) {
        List<ParameterValidationResult> resultados = new ArrayList<>(error.getParameterValidationResults());
        resultados.sort(Comparator.comparingInt(resultado -> resultado.getMethodParameter().getParameterIndex()));
        for (ParameterValidationResult resultado : resultados) {
            if (resultado instanceof ParameterErrors erros && erros.hasFieldErrors()) {
                Class<?> tipo = resultado.getMethodParameter().getParameterType();
                List<FieldError> campos = new ArrayList<>(erros.getFieldErrors());
                campos.sort(Comparator.comparing((FieldError campo) -> OrdemDosCampos.posicao(tipo, campo.getField()), OrdemDosCampos::comparar)
                    .thenComparing(campo -> OrdemDosCampos.lugarDaRegra(OrdemDosCampos.componente(tipo, campo.getField()), campo.getCode())));
                return resposta(400, mensagem(tipo, campos.get(0)));
            }
            for (MessageSourceResolvable erro : resultado.getResolvableErrors()) {
                if (erro.getDefaultMessage() != null) return resposta(400, erro.getDefaultMessage());
            }
        }
        return resposta(400, INVALIDOS);
    }

    /**
     * JSON que não deu para ler. Quando o problema é um campo com valor do tipo errado (ex.: "abc" na quantidade),
     * responde a mesma mensagem que a regra do campo daria (ex.: "A quantidade deve ser um número inteiro entre 1 e 100000.").
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<MensagemResponse> jsonInvalido(HttpMessageNotReadableException error) {
        String mensagem = error.getCause() instanceof JacksonException leitura ? MensagemDoCampo.de(leitura) : null;
        return resposta(400, mensagem != null ? mensagem : INVALIDOS);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<MensagemResponse> tipoErrado(MethodArgumentTypeMismatchException error) {
        return resposta(400, INVALIDOS);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<MensagemResponse> rotaNaoEncontrada(NoResourceFoundException error) {
        return resposta(404, "Rota não encontrada.");
    }

    /** O navegador foi fechado ou trocou de tela antes da resposta: não há para quem responder. */
    @ExceptionHandler(AsyncRequestNotUsableException.class)
    public void navegadorDesistiu(AsyncRequestNotUsableException error) {
        log.debug("O navegador desistiu da resposta: {}", error.getMessage());
    }

    /**
     * Todo o resto. Erro do banco vira uma mensagem que se entende; pedido fora do formato que o próprio Spring recusou
     * mantém o código HTTP; o que sobra é defeito do sistema: a tela recebe um aviso geral e o detalhe vai para o registro.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<MensagemResponse> outros(Exception error) {
        ErrosDoBanco.Resposta doBanco = banco.traduzir(error).orElse(null);
        if (doBanco != null) {
            // Repetido (409) é do dia a dia. Os outros a validação devia ter pego, ou o banco está fora do ar.
            if (doBanco.status() != 409) log.warn("O banco recusou a operação ({})", doBanco.mensagem(), error);
            return resposta(doBanco.status(), doBanco.mensagem());
        }
        if (error instanceof ErrorResponse recusado && recusado.getStatusCode().is4xxClientError()) {
            return resposta(recusado.getStatusCode().value(), INVALIDOS);
        }
        log.error("Erro inesperado", error);
        return resposta(500, INESPERADO);
    }

    private static ResponseEntity<MensagemResponse> resposta(int status, String mensagem) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(new MensagemResponse(mensagem));
    }
}
