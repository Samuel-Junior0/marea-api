package br.com.marea.api.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Autentica a requisição a partir do header {@code Authorization: Bearer}.
 *
 * <p>O usuário é recarregado do banco a cada requisição para validar
 * existência, situação ativa e {@code tokenVersion}.</p>
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String PREFIXO_BEARER = "Bearer ";

    private final JwtService jwtService;
    private final UsuarioDetailsService usuarioDetailsService;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            UsuarioDetailsService usuarioDetailsService) {

        this.jwtService = jwtService;
        this.usuarioDetailsService = usuarioDetailsService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String token = extrairToken(request);

        if (token != null
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            autenticar(request, token);
        }

        filterChain.doFilter(request, response);
    }

    private void autenticar(HttpServletRequest request, String token) {
        try {
            Claims claims = jwtService.validarToken(token);

            Long usuarioId = Long.valueOf(claims.getSubject());
            UsuarioDetails usuario = usuarioDetailsService.carregarPorId(usuarioId);

            if (!usuario.isEnabled()
                    || !tokenVersionConfere(claims, usuario.getTokenVersion())) {
                return;
            }

            UsernamePasswordAuthenticationToken autenticacao =
                    new UsernamePasswordAuthenticationToken(
                            usuario, null, usuario.getAuthorities());

            autenticacao.setDetails(
                    new WebAuthenticationDetailsSource().buildDetails(request));

            SecurityContextHolder.getContext().setAuthentication(autenticacao);

        } catch (JwtException | IllegalArgumentException | UsernameNotFoundException excecao) {
            // Token inválido/expirado ou usuário inexistente: segue sem autenticar.
            SecurityContextHolder.clearContext();
        }
    }

    private String extrairToken(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);

        if (header == null || !header.startsWith(PREFIXO_BEARER)) {
            return null;
        }

        String token = header.substring(PREFIXO_BEARER.length()).trim();

        return token.isEmpty() ? null : token;
    }

    private boolean tokenVersionConfere(Claims claims, int tokenVersionAtual) {
        Object valor = claims.get("tv");

        return valor instanceof Number numero
                && numero.intValue() == tokenVersionAtual;
    }
}
