package br.com.marea.api.repository;

import br.com.marea.api.model.ItemPedido;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ItemPedidoRepository extends JpaRepository<ItemPedido, Long> {

    List<ItemPedido> findByPedidoId(Long pedidoId);

    boolean existsByPedidoId(Long pedidoId);

    boolean existsByVariacaoProdutoId(Long produtoId);

    boolean existsByVariacaoId(Long variacaoId);
}
