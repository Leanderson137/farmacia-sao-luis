package br.com.farmaciasaoluis.comum.erro;

/**
 * Erro com mensagem pronta para a pessoa ler na tela. Sozinha, quer dizer que o pedido não pode ser atendido como veio
 * (resposta 400). As filhas dizem o motivo pelo nome, e só elas sabem o código HTTP:
 * {@link NaoEncontradoException}, {@link ConflitoException} e {@link FalhaInternaException}.
 */
public class ApiException extends RuntimeException {

    private final int status;

    public ApiException(String message) {
        this(message, 400, null);
    }

    protected ApiException(String message, int status, Throwable causa) {
        super(message, causa);
        this.status = status;
    }

    public int status() {
        return status;
    }
}
