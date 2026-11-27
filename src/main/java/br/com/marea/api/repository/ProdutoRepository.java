package br.com.marea.api.repository;

import br.com.marea.api.model.Produto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface ProdutoRepository extends BaseRepository<Produto> {

    Optional<Produto> findBySlug(String slug);

    boolean existsBySlug(String slug);

    List<Produto> findByAtivo(boolean ativo);

    List<Produto> findByNomeContainingIgnoreCase(String nome);

    List<Produto> findByCategoriaId(Long categoriaId);

    List<Produto> findByCategoriaIdAndAtivo(Long categoriaId, boolean ativo);

    List<Produto> findByPrecoBetween(BigDecimal inicio, BigDecimal fim);

    boolean existsByCategoriaId(Long categoriaId);
}
