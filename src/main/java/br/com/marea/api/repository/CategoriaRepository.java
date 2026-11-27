package br.com.marea.api.repository;

import br.com.marea.api.model.Categoria;

import java.util.List;
import java.util.Optional;

public interface CategoriaRepository extends BaseRepository<Categoria> {

    Optional<Categoria> findByNomeIgnoreCase(String nome);

    Optional<Categoria> findBySlug(String slug);

    Optional<Categoria> findBySlugIgnoreCase(String slug);

    boolean existsByNomeIgnoreCase(String nome);

    boolean existsBySlug(String slug);

    boolean existsBySlugIgnoreCase(String slug);

    List<Categoria> findByAtivo(boolean ativo);

    List<Categoria> findByNomeContainingIgnoreCase(String nome);

}