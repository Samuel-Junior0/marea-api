package br.com.marea.api.usuarioTests;

import br.com.marea.api.model.Usuario;
import br.com.marea.api.repository.UsuarioRepository;
import br.com.marea.api.util.enuns.TipoPerfil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = {
        "spring.flyway.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:testdb",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})class UsuarioRepositoryTest {

    @Autowired
    private UsuarioRepository usuarioRepository;

    private Usuario criarUsuario(
            String nome,
            String email,
            String cpf,
            String telefone,
            TipoPerfil tipoPerfil,
            boolean ativo
    ) {
        Usuario usuario = new Usuario();
        usuario.setNome(nome);
        usuario.setEmail(email);
        usuario.setSenhaHash("senha-hash-teste");
        usuario.setCpf(cpf);
        usuario.setTelefone(telefone);
        usuario.setTipoPerfil(tipoPerfil);
        usuario.setAtivo(ativo);

        return usuarioRepository.save(usuario);
    }

    @Test
    void deveSalvarUsuario() {
        Usuario usuario = criarUsuario(
                "João Silva",
                "joao@email.com",
                "12345678901",
                "11999999999",
                TipoPerfil.CLIENTE,
                true
        );

        assertNotNull(usuario.getId());
    }

    @Test
    void deveBuscarUsuarioPorEmail() {
        criarUsuario(
                "Maria Silva",
                "maria@email.com",
                "12345678902",
                "11988888888",
                TipoPerfil.CLIENTE,
                true
        );

        Optional<Usuario> resultado =
                usuarioRepository.findByEmail("maria@email.com");

        assertTrue(resultado.isPresent());
        assertEquals("Maria Silva", resultado.get().getNome());
    }

    @Test
    void deveVerificarSeEmailExiste() {
        criarUsuario(
                "Pedro Silva",
                "pedro@email.com",
                "12345678903",
                "11977777777",
                TipoPerfil.CLIENTE,
                true
        );

        assertTrue(usuarioRepository.existsByEmail("pedro@email.com"));
        assertFalse(usuarioRepository.existsByEmail("inexistente@email.com"));
    }

    @Test
    void deveVerificarSeCpfExiste() {
        criarUsuario(
                "Ana Silva",
                "ana@email.com",
                "12345678904",
                "11966666666",
                TipoPerfil.CLIENTE,
                true
        );

        assertTrue(usuarioRepository.existsByCpf("12345678904"));
        assertFalse(usuarioRepository.existsByCpf("00000000000"));
    }

    @Test
    void deveBuscarUsuarioPorNomeParcial() {
        criarUsuario(
                "Carlos Eduardo",
                "carlos@email.com",
                "12345678905",
                "11955555555",
                TipoPerfil.CLIENTE,
                true
        );

        List<Usuario> resultado =
                usuarioRepository.findByNomeContainingIgnoreCase("carlos");

        assertFalse(resultado.isEmpty());
    }

    @Test
    void deveBuscarUsuariosPorStatus() {
        criarUsuario(
                "Usuario Ativo",
                "ativo@email.com",
                "12345678906",
                "11944444444",
                TipoPerfil.CLIENTE,
                true
        );

        List<Usuario> resultado = usuarioRepository.findByAtivo(true);

        assertFalse(resultado.isEmpty());
        assertTrue(resultado.stream().allMatch(Usuario::isAtivo));
    }

    @Test
    void deveBuscarUsuariosPorTelefone() {
        criarUsuario(
                "Lucas Silva",
                "lucas@email.com",
                "12345678907",
                "11933333333",
                TipoPerfil.CLIENTE,
                true
        );

        List<Usuario> resultado =
                usuarioRepository.findByTelefone("11933333333");

        assertFalse(resultado.isEmpty());
    }

    @Test
    void deveBuscarUsuariosPorTipoPerfil() {
        criarUsuario(
                "Admin Teste",
                "admin@email.com",
                "12345678908",
                "11922222222",
                TipoPerfil.ADMIN,
                true
        );

        List<Usuario> resultado =
                usuarioRepository.findByTipoPerfil(TipoPerfil.ADMIN);

        assertFalse(resultado.isEmpty());
    }

    @Test
    void deveBuscarUsuariosPorTipoPerfilEStatus() {
        criarUsuario(
                "Admin Ativo",
                "adminativo@email.com",
                "12345678909",
                "11911111111",
                TipoPerfil.ADMIN,
                true
        );

        List<Usuario> resultado =
                usuarioRepository.findByTipoPerfilAndAtivo(
                        TipoPerfil.ADMIN,
                        true
                );

        assertFalse(resultado.isEmpty());
        assertTrue(resultado.stream().allMatch(Usuario::isAtivo));
    }

    @Test
    void deveAtualizarUsuario() {
        Usuario usuario = criarUsuario(
                "Nome Antigo",
                "atualizar@email.com",
                "12345678910",
                "11900000000",
                TipoPerfil.CLIENTE,
                true
        );

        usuario.setNome("Nome Atualizado");

        usuarioRepository.saveAndFlush(usuario);

        Usuario atualizado = usuarioRepository.findById(usuario.getId())
                .orElseThrow();

        assertEquals("Nome Atualizado", atualizado.getNome());
    }

    @Test
    void deveExcluirUsuario() {
        Usuario usuario = criarUsuario(
                "Usuario Excluir",
                "excluir@email.com",
                "12345678911",
                "11888888888",
                TipoPerfil.CLIENTE,
                true
        );

        Long id = usuario.getId();

        usuarioRepository.deleteById(id);

        assertFalse(usuarioRepository.existsById(id));
    }
}