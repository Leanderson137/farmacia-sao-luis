package br.com.farmaciasaoluis.comum.erro;

/** Erro com mensagem para o usuário e o código HTTP da resposta (400 por padrão). */
public class ApiException extends RuntimeException {

    private final int status;

    public ApiException(String message) {
        this(message, 400);
    }

    public ApiException(String message, int status) {
        super(message);
        this.status = status;
    }

    public int status() {
        return status;
    }
}
