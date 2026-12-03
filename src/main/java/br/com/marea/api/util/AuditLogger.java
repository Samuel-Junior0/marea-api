package br.com.marea.api.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Registro de eventos de segurança para investigação de incidentes.
 *
 * <p>Nunca registra senha, token ou corpo da requisição.</p>
 */
public final class AuditLogger {

    private static final Logger LOGGER =
            LoggerFactory.getLogger("br.com.marea.api.audit");

    private AuditLogger() {
    }

    public static void loginFalhou(String email, String ip) {
        LOGGER.warn("evento=LOGIN_FALHOU email={} ip={}", email, ip);
    }

    public static void loginSucesso(String email, String ip) {
        LOGGER.info("evento=LOGIN_SUCESSO email={} ip={}", email, ip);
    }

    public static void naoAutenticado(String metodo, String caminho, String ip) {
        LOGGER.warn("evento=NAO_AUTENTICADO metodo={} caminho={} ip={}",
                metodo, caminho, ip);
    }

    public static void acessoNegado(
            String usuario, String metodo, String caminho, String ip) {
        LOGGER.warn("evento=ACESSO_NEGADO usuario={} metodo={} caminho={} ip={}",
                usuario, metodo, caminho, ip);
    }

    public static void requisicaoAlteracao(
            String usuario, String metodo, String caminho, int status, String ip) {
        LOGGER.info("evento=ALTERACAO usuario={} metodo={} caminho={} status={} ip={}",
                usuario, metodo, caminho, status, ip);
    }
}
