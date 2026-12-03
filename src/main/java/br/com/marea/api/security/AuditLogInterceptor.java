package br.com.marea.api.security;

import br.com.marea.api.util.AuditLogger;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Set;

/**
 * Registra requisições de escrita na API para auditoria.
 *
 * <p>O log contém apenas usuário, método, caminho, status e IP; nunca o corpo
 * da requisição, senha ou token.</p>
 */
@Component
public class AuditLogInterceptor implements HandlerInterceptor {

    private static final Set<String> METODOS_DE_ESCRITA =
            Set.of("POST", "PUT", "PATCH", "DELETE");

    @Override
    public void afterCompletion(
            HttpServletRequest request,
            HttpServletResponse response,
            Object handler,
            Exception ex) {

        if (!METODOS_DE_ESCRITA.contains(request.getMethod())
                || !request.getRequestURI().startsWith("/api")) {
            return;
        }

        AuditLogger.requisicaoAlteracao(
                usuarioAtual(),
                request.getMethod(),
                request.getRequestURI(),
                response.getStatus(),
                request.getRemoteAddr());
    }

    private String usuarioAtual() {

        Authentication autenticacao =
                SecurityContextHolder.getContext().getAuthentication();

        if (autenticacao == null
                || !autenticacao.isAuthenticated()
                || autenticacao instanceof AnonymousAuthenticationToken) {
            return "anonimo";
        }

        return autenticacao.getName();
    }
}
