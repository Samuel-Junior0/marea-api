package br.com.marea.api.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Set;

/**
 * Impede que respostas com token ou dados pessoais sejam armazenadas em
 * caches de intermediários.
 *
 * <p>Aplicado ao login (devolve o JWT) e a /api/auth/me (dados do usuário).</p>
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class NoStoreCacheFilter extends OncePerRequestFilter {

    private static final Set<String> ROTAS_SENSIVEIS = Set.of(
            "/api/auth/login",
            "/api/auth/me");

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        if (ROTAS_SENSIVEIS.contains(request.getServletPath())) {
            response.setHeader(HttpHeaders.CACHE_CONTROL, "no-store");
            response.setHeader(HttpHeaders.PRAGMA, "no-cache");
        }

        filterChain.doFilter(request, response);
    }
}
