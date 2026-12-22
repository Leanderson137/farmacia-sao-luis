package br.com.farmaciasaoluis.comum.erro;

/** Algo falhou do lado do sistema, e não no que a pessoa pediu (resposta 500). A causa vai para o registro (log). */
public class FalhaInternaException extends ApiException {

    public FalhaInternaException(String message) {
        this(message, null);
    }

    public FalhaInternaException(String message, Throwable causa) {
        super(message, 500, causa);
    }
}
