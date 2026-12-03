package br.com.marea.api.repository;

import br.com.marea.api.model.ProdutoVariacao;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ProdutoVariacaoRepository extends BaseRepository<ProdutoVariacao> {

    Optional<ProdutoVariacao> findBySku(String sku);

    boolean existsBySku(String sku);

    boolean existsBySkuAndIdNot(String sku, Long id);

    List<ProdutoVariacao> findByProdutoId(Long produtoId);

    List<ProdutoVariacao> findByProdutoIdAndAtivo(Long produtoId, boolean ativo);

    long countByProdutoIdAndAtivoTrue(Long produtoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select v
            from ProdutoVariacao v
            join fetch v.produto p
            join fetch p.categoria
            where v.id = :id
            """)
    Optional<ProdutoVariacao> findByIdParaAtualizacao(@Param("id") Long id);
}
