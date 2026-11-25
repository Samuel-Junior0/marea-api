package br.com.marea.api.repository;

import br.com.marea.api.model.Usuario;
import br.com.marea.api.util.enuns.TipoPerfil;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends BaseRepository<Usuario> {

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByCpf(String cpf);

    List<Usuario> findByAtivo(boolean ativo);

    List<Usuario> findByNomeContainingIgnoreCase(String nome);

    List<Usuario> findByTelefone(String telefone);

    List<Usuario> findByTipoPerfil(TipoPerfil tipoPerfil);

    List<Usuario> findByTipoPerfilAndAtivo(TipoPerfil tipoPerfil, boolean ativo);



}