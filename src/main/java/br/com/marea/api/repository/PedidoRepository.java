package br.com.marea.api.repository;

import br.com.marea.api.model.Pedido;
import br.com.marea.api.util.enuns.StatusPedido;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface PedidoRepository extends BaseRepository<Pedido> {

    List<Pedido> findByUsuarioId(Long usuarioId);

    List<Pedido> findByStatus(StatusPedido status);

    List<Pedido> findByUsuarioIdAndStatus(Long usuarioId, StatusPedido status);

    Optional<Pedido> findByIdAndUsuarioId(Long id, Long usuarioId);

    List<Pedido> findByEnderecoId(Long enderecoId);

    boolean existsByEnderecoId(Long enderecoId);

    List<Pedido> findByStatusAndCriadoEmBefore(StatusPedido status, Instant limite);
}
