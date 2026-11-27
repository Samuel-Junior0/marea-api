package br.com.marea.api.exception;

/**
 * Limite de tentativas de login excedido.
 */
public class TooManyRequestsException extends RuntimeException {

    public TooManyRequestsException(String mensagem) {
        super(mensagem);
    }
}
