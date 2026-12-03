package br.com.marea.api.notificacao;

import br.com.marea.api.util.enuns.StatusPedido;

/**
 * Evento publicado após a alteração de status de um pedido.
 * Contém apenas os dados necessários para a notificação, sem entidades JPA.
 */
public record PedidoStatusAlteradoEvent(
        Long pedidoId,
        String email,
        String nomeCliente,
        StatusPedido status) {
}
