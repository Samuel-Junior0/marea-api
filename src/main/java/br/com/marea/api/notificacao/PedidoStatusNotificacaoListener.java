package br.com.marea.api.notificacao;

import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Dispara a notificação somente depois que a transação do pedido é confirmada,
 * evitando e-mail para uma alteração que sofreu rollback.
 */
@Component
public class PedidoStatusNotificacaoListener {

    private final NotificacaoService notificacaoService;

    public PedidoStatusNotificacaoListener(NotificacaoService notificacaoService) {
        this.notificacaoService = notificacaoService;
    }

    @Async
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT,
            fallbackExecution = true)
    public void aoAlterarStatus(PedidoStatusAlteradoEvent evento) {
        notificacaoService.enviarStatus(evento);
    }

    @Async
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT,
            fallbackExecution = true)
    public void aoAtualizarRastreio(PedidoRastreioAtualizadoEvent evento) {
        notificacaoService.enviarRastreio(evento);
    }
}
