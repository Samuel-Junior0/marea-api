package br.com.marea.api.exception;

/**
 * Credenciais de login inválidas. Não revela se o e-mail existe.
 */
public class CredenciaisInvalidasException extends RuntimeException {

    public CredenciaisInvalidasException(String mensagem) {
        super(mensagem);
    }
}
