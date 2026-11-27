package br.com.marea.api.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Regras de autorização por recurso usadas nas expressões {@code @PreAuthorize}.
 */
@Component("acessoService")
public class AcessoService {

    public boolean ehProprietario(Long usuarioId) {
        if (usuarioId == null) {
            return false;
        }

        Authentication autenticacao =
                SecurityContextHolder.getContext().getAuthentication();

        if (autenticacao == null || !autenticacao.isAuthenticated()) {
            return false;
        }

        Object principal = autenticacao.getPrincipal();

        return principal instanceof UsuarioDetails usuario
                && usuarioId.equals(usuario.getId());
    }
}
