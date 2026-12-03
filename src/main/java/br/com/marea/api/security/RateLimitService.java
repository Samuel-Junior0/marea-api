package br.com.marea.api.security;

import br.com.marea.api.exception.TooManyRequestsException;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rate limit para operações sensíveis além do login.
 *
 * <p>Cobre o cadastro público de clientes (por IP) e a troca de senha (por
 * usuário). É in-memory e por instância; em produção com múltiplas instâncias,
 * substituir por Redis/Bucket4j.</p>
 */
@Component
public class RateLimitService {

    private static final int MAXIMO_CADASTROS = 5;
    private static final Duration JANELA_CADASTRO = Duration.ofMinutes(10);

    private static final int MAXIMO_TROCAS_SENHA = 5;
    private static final Duration JANELA_TROCA_SENHA = Duration.ofMinutes(15);

    private static final String MENSAGEM_CADASTRO =
            "Muitas tentativas de cadastro. Tente novamente mais tarde.";

    private static final String MENSAGEM_TROCA_SENHA =
            "Muitas tentativas de troca de senha. Tente novamente mais tarde.";

    private final Map<String, Deque<Instant>> registros =
            new ConcurrentHashMap<>();

    private final Clock clock;

    public RateLimitService(Clock clock) {
        this.clock = clock;
    }

    public void verificarCadastro(String ip) {
        registrar("cadastro|" + (ip == null ? "" : ip),
                MAXIMO_CADASTROS, JANELA_CADASTRO, MENSAGEM_CADASTRO);
    }

    public void verificarTrocaSenha(Long usuarioId) {
        registrar("senha|" + usuarioId,
                MAXIMO_TROCAS_SENHA, JANELA_TROCA_SENHA, MENSAGEM_TROCA_SENHA);
    }

    public void limparTrocaSenha(Long usuarioId) {
        registros.remove("senha|" + usuarioId);
    }

    private void registrar(
            String chave,
            int maximo,
            Duration janela,
            String mensagem) {

        Instant agora = clock.instant();
        Instant limite = agora.minus(janela);

        Deque<Instant> marcas = registros.computeIfAbsent(
                chave, ignorado -> new ArrayDeque<>());

        synchronized (marcas) {
            removerExpiradas(marcas, limite);

            if (marcas.size() >= maximo) {
                throw new TooManyRequestsException(mensagem);
            }

            marcas.addLast(agora);
        }

        limparEntradasAntigas(limite);
    }

    private void limparEntradasAntigas(Instant limite) {
        registros.entrySet().removeIf(entrada -> {
            Deque<Instant> marcas = entrada.getValue();

            synchronized (marcas) {
                removerExpiradas(marcas, limite);
                return marcas.isEmpty();
            }
        });
    }

    private void removerExpiradas(Deque<Instant> marcas, Instant limite) {
        while (!marcas.isEmpty() && marcas.peekFirst().isBefore(limite)) {
            marcas.pollFirst();
        }
    }
}
