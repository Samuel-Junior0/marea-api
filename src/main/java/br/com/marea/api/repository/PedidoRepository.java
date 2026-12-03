package br.com.marea.api.repository;

import br.com.marea.api.model.Pedido;
import br.com.marea.api.util.enuns.StatusPedido;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    Optional<Pedido> findByUsuarioIdAndIdempotencyKey(
            Long usuarioId, String idempotencyKey);

    @Query("""
            select p.id
            from Pedido p
            where p.status = :status and p.criadoEm < :limite
            """)
    List<Long> findIdsByStatusAndCriadoEmBefore(
            @Param("status") StatusPedido status,
            @Param("limite") Instant limite);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pedido p where p.id = :id")
    Optional<Pedido> findByIdParaAtualizacao(@Param("id") Long id);
}
