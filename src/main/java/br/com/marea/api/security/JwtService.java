package br.com.marea.api.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Date;

/**
 * Geração e validação dos access tokens JWT.
 */
@Service
public class JwtService {

    private final JwtProperties propriedades;
    private final Clock clock;

    public JwtService(JwtProperties propriedades, Clock clock) {
        this.propriedades = propriedades;
        this.clock = clock;
    }

    public String gerarToken(UsuarioDetails usuario) {
        Instant agora = clock.instant();

        return Jwts.builder()
                .subject(String.valueOf(usuario.getId()))
                .claim("perfil", usuario.getPerfil().name())
                .claim("tv", usuario.getTokenVersion())
                .issuer(propriedades.getIssuer())
                .issuedAt(Date.from(agora))
                .expiration(Date.from(agora.plusMillis(propriedades.getExpirationMs())))
                .signWith(chave())
                .compact();
    }

    public Claims validarToken(String token) {
        return Jwts.parser()
                .verifyWith(chave())
                .requireIssuer(propriedades.getIssuer())
                .clock(() -> Date.from(clock.instant()))
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public Instant expiracaoDoToken() {
        return clock.instant().plusMillis(propriedades.getExpirationMs());
    }

    private SecretKey chave() {
        return Keys.hmacShaKeyFor(
                propriedades.getSecret().getBytes(StandardCharsets.UTF_8));
    }
}
