package br.com.marea.api.repository;

import br.com.marea.api.model.Endereco;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface EnderecoRepository extends BaseRepository<Endereco>{

    Optional<Endereco> findByUsuarioIdAndPrincipalTrue(Long usuarioId);

    // Filtros
    List<Endereco> findByUsuarioIdAndAtivo(Long usuarioId, boolean ativo);

    List<Endereco> findByCep(String cep);

    List<Endereco> findByCidadeIgnoreCase(String cidade);

    List<Endereco> findByUsuarioId(Long usuarioId);

    List<Endereco> findByUsuarioIdAndCriadoEmBetween(
            Long usuarioId, Instant inicio, Instant fim);

    List<Endereco> findByUsuarioIdAndAtualizadoEmBetween(
            Long usuarioId, Instant inicio, Instant fim);

    List<Endereco> findByUfIgnoreCase(String uf);

    boolean existsByUsuarioIdAndPrincipalTrue(Long usuarioId);
}
