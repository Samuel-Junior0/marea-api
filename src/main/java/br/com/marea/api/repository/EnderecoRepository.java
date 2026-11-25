package br.com.marea.api.repository;

import br.com.marea.api.model.Endereco;
import br.com.marea.api.model.Usuario;

import java.util.List;
import java.util.Optional;

public interface EnderecoRepository extends BaseRepository<Endereco>{

    Optional<Endereco> findByUsuarioIdAndPrincipalTrue(Long usuarioId);

    // Filtros
    List<Endereco> findByUsuarioIdAndAtivo(Long usuarioId, boolean ativo);

    List<Endereco> findByCep(String cep);

    List<Endereco> findByCidadeIgnoreCase(String cidade);

    List<Endereco> findByUsuario(Usuario usuario);

    List<Endereco> findByUsuarioId(Long usuarioId);

    List<Endereco> findByUfIgnoreCase(String uf);

    boolean existsByUsuarioIdAndPrincipalTrue(Long usuarioId);
}
