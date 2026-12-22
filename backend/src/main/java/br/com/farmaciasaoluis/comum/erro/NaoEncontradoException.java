package br.com.farmaciasaoluis.comum.erro;

/** O registro pedido não existe (resposta 404). */
public class NaoEncontradoException extends ApiException {

    public NaoEncontradoException(String message) {
        super(message, 404, null);
    }
}
