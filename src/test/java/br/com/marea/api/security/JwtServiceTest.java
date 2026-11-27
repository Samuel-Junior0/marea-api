package br.com.marea.api.security;

import br.com.marea.api.model.Usuario;
import br.com.marea.api.util.enuns.TipoPerfil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    private static final Instant AGORA = Instant.parse("2026-01-01T12:00:00Z");
    private static final String SEGREDO =
            "segredo-de-teste-com-pelo-menos-32-caracteres";
    private static final String OUTRO_SEGREDO =
            "outro-segredo-de-teste-com-32-caracteres-ok";

    private JwtProperties propriedades(String segredo) {
        JwtProperties propriedades = new JwtProperties();
        propriedades.setSecret(segredo);
        propriedades.setExpirationMs(1_800_000);
        propriedades.setIssuer("marea-api-test");
        return propriedades;
    }

    private UsuarioDetails usuario() {
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 42L);
        usuario.setNome("Ana Silva");
        usuario.setEmail("ana@exemplo.com");
        usuario.setSenhaHash("hash");
        usuario.setTipoPerfil(TipoPerfil.CLIENTE);
        usuario.setAtivo(true);
        usuario.setTokenVersion(3);

        return new UsuarioDetails(usuario);
    }

    private JwtService jwtService(String segredo, Instant instante) {
        return new JwtService(
                propriedades(segredo),
                Clock.fixed(instante, ZoneOffset.UTC));
    }

    @Test
    void deveGerarELerClaimsDoToken() {
        JwtService jwtService = jwtService(SEGREDO, AGORA);

        String token = jwtService.gerarToken(usuario());

        assertNotNull(token);

        Claims claims = jwtService.validarToken(token);

        assertEquals("42", claims.getSubject());
        assertEquals("CLIENTE", claims.get("perfil", String.class));
        assertEquals(3, ((Number) claims.get("tv")).intValue());
        assertEquals("marea-api-test", claims.getIssuer());
        assertEquals(AGORA, claims.getIssuedAt().toInstant());
        assertEquals(AGORA.plusMillis(1_800_000),
                claims.getExpiration().toInstant());
    }

    @Test
    void deveRejeitarTokenExpirado() {
        JwtService gerador = jwtService(SEGREDO, AGORA);
        String token = gerador.gerarToken(usuario());

        JwtService validador = jwtService(
                SEGREDO, AGORA.plus(31, ChronoUnit.MINUTES));

        assertThrows(ExpiredJwtException.class,
                () -> validador.validarToken(token));
    }

    @Test
    void deveRejeitarTokenComAssinaturaInvalida() {
        String token = jwtService(SEGREDO, AGORA).gerarToken(usuario());

        JwtService validador = jwtService(OUTRO_SEGREDO, AGORA);

        assertThrows(JwtException.class,
                () -> validador.validarToken(token));
    }
}
