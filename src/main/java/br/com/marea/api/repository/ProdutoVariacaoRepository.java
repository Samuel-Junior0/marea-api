package br.com.marea.api.repository;

import br.com.marea.api.model.ProdutoVariacao;

import java.util.List;
import java.util.Optional;

public interface ProdutoVariacaoRepository extends BaseRepository<ProdutoVariacao> {

    Optional<ProdutoVariacao> findBySku(String sku);

    boolean existsBySku(String sku);

    boolean existsBySkuAndIdNot(String sku, Long id);

    List<ProdutoVariacao> findByProdutoId(Long produtoId);

    List<ProdutoVariacao> findByProdutoIdAndAtivo(Long produtoId, boolean ativo);

    long countByProdutoIdAndAtivoTrue(Long produtoId);
}
