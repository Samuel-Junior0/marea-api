package br.com.marea.api.notificacao;

/**
 * Evento publicado após o registro do código de rastreio de um pedido.
 */
public record PedidoRastreioAtualizadoEvent(
        Long pedidoId,
        String email,
        String nomeCliente,
        String codigoRastreio) {
}
