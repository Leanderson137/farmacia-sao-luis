package br.com.farmaciasaoluis.comum.erro;

/** O registro existe, mas a situação dele não permite a operação, ou ele já existe (resposta 409). */
public class ConflitoException extends ApiException {

    public ConflitoException(String message) {
        super(message, 409, null);
    }
}
