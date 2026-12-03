package br.com.marea.api.job;

import br.com.marea.api.service.PedidoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Cancela pedidos que ficaram aguardando pagamento além do prazo,
 * devolvendo o estoque reservado (RF-03).
 */
@Component
public class PedidoExpiracaoJob {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(PedidoExpiracaoJob.class);

    private final PedidoService pedidoService;

    public PedidoExpiracaoJob(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    @Scheduled(fixedDelayString = "${app.pedido.expiracao-intervalo-ms:900000}")
    public void cancelarPedidosExpirados() {

        int cancelados = pedidoService.cancelarExpirados();

        if (cancelados > 0) {
            LOGGER.info("Pedidos cancelados por expiração: {}", cancelados);
        }
    }
}
