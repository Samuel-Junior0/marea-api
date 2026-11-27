package br.com.marea.api.security;

import br.com.marea.api.exception.TooManyRequestsException;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rate limit de tentativas de login por e-mail + IP.
 *
 * <p>In-memory e por instância. Em produção com múltiplas instâncias, usar
 * Redis/Bucket4j.</p>
 */
@Component
public class LoginAttemptService {

    private static final int MAXIMO_FALHAS = 5;
    private static final Duration JANELA = Duration.ofMinutes(15);
    private static final String MENSAGEM_LIMITE =
            "Muitas tentativas de login. Tente novamente mais tarde.";

    private final Map<String, Deque<Instant>> tentativas =
            new ConcurrentHashMap<>();

    private final Clock clock;

    public LoginAttemptService(Clock clock) {
        this.clock = clock;
    }

    public void verificarBloqueio(String email, String ip) {
        String chave = chave(email, ip);
        Instant limite = clock.instant().minus(JANELA);

        Deque<Instant> falhas = tentativas.get(chave);

        if (falhas == null) {
            return;
        }

        synchronized (falhas) {
            removerExpiradas(falhas, limite);

            if (falhas.isEmpty()) {
                tentativas.remove(chave, falhas);
                return;
            }

            if (falhas.size() >= MAXIMO_FALHAS) {
                throw new TooManyRequestsException(MENSAGEM_LIMITE);
            }
        }

        limparEntradasAntigas(limite);
    }

    public void registrarFalha(String email, String ip) {
        String chave = chave(email, ip);

        Deque<Instant> falhas = tentativas.computeIfAbsent(
                chave, ignorado -> new ArrayDeque<>());

        synchronized (falhas) {
            falhas.addLast(clock.instant());
        }

        limparEntradasAntigas(clock.instant().minus(JANELA));
    }

    public void limpar(String email, String ip) {
        tentativas.remove(chave(email, ip));
    }

    private String chave(String email, String ip) {
        String emailNormalizado = email == null
                ? ""
                : email.trim().toLowerCase(Locale.ROOT);

        return emailNormalizado + "|" + (ip == null ? "" : ip);
    }

    private void limparEntradasAntigas(Instant limite) {
        tentativas.entrySet().removeIf(entrada -> {
            Deque<Instant> falhas = entrada.getValue();

            synchronized (falhas) {
                removerExpiradas(falhas, limite);
                return falhas.isEmpty();
            }
        });
    }

    private void removerExpiradas(Deque<Instant> falhas, Instant limite) {
        while (!falhas.isEmpty() && falhas.peekFirst().isBefore(limite)) {
            falhas.pollFirst();
        }
    }
}
