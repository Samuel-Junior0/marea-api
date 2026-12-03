package br.com.marea.api.security;

import br.com.marea.api.exception.TooManyRequestsException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RateLimitServiceTest {

    private static final Instant AGORA =
            Instant.parse("2026-12-03T12:00:00Z");

    @Test
    void devePermitirCadastrosDentroDoLimite() {
        RateLimitService service = new RateLimitService(
                Clock.fixed(AGORA, ZoneOffset.UTC));

        for (int i = 0; i < 5; i++) {
            assertDoesNotThrow(() -> service.verificarCadastro("10.0.0.1"));
        }
    }

    @Test
    void deveBloquearCadastroAcimaDoLimite() {
        RateLimitService service = new RateLimitService(
                Clock.fixed(AGORA, ZoneOffset.UTC));

        for (int i = 0; i < 5; i++) {
            service.verificarCadastro("10.0.0.2");
        }

        assertThrows(TooManyRequestsException.class,
                () -> service.verificarCadastro("10.0.0.2"));
    }

    @Test
    void deveLiberarAposJanelaDeTempo() {
        Instant[] agora = {AGORA};
        Clock clock = new Clock() {
            @Override
            public ZoneOffset getZone() {
                return ZoneOffset.UTC;
            }

            @Override
            public Clock withZone(java.time.ZoneId zone) {
                return this;
            }

            @Override
            public Instant instant() {
                return agora[0];
            }
        };

        RateLimitService service = new RateLimitService(clock);

        for (int i = 0; i < 5; i++) {
            service.verificarCadastro("10.0.0.3");
        }

        agora[0] = AGORA.plusSeconds(11 * 60);

        assertDoesNotThrow(() -> service.verificarCadastro("10.0.0.3"));
    }

    @Test
    void deveBloquearTrocaDeSenhaAcimaDoLimite() {
        RateLimitService service = new RateLimitService(
                Clock.fixed(AGORA, ZoneOffset.UTC));

        for (int i = 0; i < 5; i++) {
            service.verificarTrocaSenha(1L);
        }

        assertThrows(TooManyRequestsException.class,
                () -> service.verificarTrocaSenha(1L));
    }

    @Test
    void deveLimparContadorAposTrocaBemSucedida() {
        RateLimitService service = new RateLimitService(
                Clock.fixed(AGORA, ZoneOffset.UTC));

        for (int i = 0; i < 5; i++) {
            service.verificarTrocaSenha(2L);
        }

        service.limparTrocaSenha(2L);

        assertDoesNotThrow(() -> service.verificarTrocaSenha(2L));
    }
}
