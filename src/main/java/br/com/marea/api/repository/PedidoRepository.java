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

    boolean existsByEnderecoId(Long enderecoId);

    boolean existsByCupomId(Long cupomId);

    Optional<Pedido> findByUsuarioIdAndIdempotencyKey(
            Long usuarioId, String idempotencyKey);

    // Carrega os itens, as variações e os produtos em uma única consulta
    // para os relatórios, evitando N+1.
    @Query("""
            select distinct p
            from Pedido p
            left join fetch p.itens i
            left join fetch i.variacao v
            left join fetch v.produto
            where p.criadoEm between :inicio and :fim
            """)
    List<Pedido> findComItensPorPeriodo(
            @Param("inicio") Instant inicio,
            @Param("fim") Instant fim);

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
