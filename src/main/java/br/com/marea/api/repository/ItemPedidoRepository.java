package br.com.marea.api.repository;

import br.com.marea.api.model.ItemPedido;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ItemPedidoRepository extends JpaRepository<ItemPedido, Long> {

    boolean existsByVariacaoProdutoId(Long produtoId);
}
