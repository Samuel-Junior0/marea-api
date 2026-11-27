
package br.com.marea.api.enderecoTests;

import br.com.marea.api.model.Endereco;
import br.com.marea.api.model.Usuario;
import br.com.marea.api.repository.EnderecoRepository;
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
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class EnderecoRepositoryTest {

    @Autowired
    private EnderecoRepository enderecoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    private Usuario criarUsuario() {
        Usuario usuario = new Usuario();

        usuario.setNome("João Silva");
        usuario.setEmail("joao@email.com");
        usuario.setCpf("12345678901");
        usuario.setSenhaHash("senha-hash");
        usuario.setTelefone("83999999999");
        usuario.setTipoPerfil(TipoPerfil.CLIENTE);
        usuario.setAtivo(true);

        return usuarioRepository.save(usuario);
    }

    private Endereco criarEndereco() {
        Usuario usuario = criarUsuario();

        Endereco endereco = new Endereco();
        endereco.setUsuario(usuario);
        endereco.setApelido("Casa");
        endereco.setDestinatario("João Silva");
        endereco.setCep("58000000");
        endereco.setLogradouro("Rua Principal");
        endereco.setNumero("100");
        endereco.setComplemento("Apartamento 101");
        endereco.setBairro("Centro");
        endereco.setCidade("João Pessoa");
        endereco.setUf("PB");
        endereco.setPrincipal(true);
        endereco.setAtivo(true);

        return enderecoRepository.save(endereco);
    }

    @Test
    void deveCadastrarEndereco() {
        Endereco endereco = criarEndereco();

        assertNotNull(endereco.getId());
        assertEquals("Rua Principal", endereco.getLogradouro());
    }

    @Test
    void deveBuscarEnderecoPorId() {
        Endereco endereco = criarEndereco();

        Optional<Endereco> resultado =
                enderecoRepository.findById(endereco.getId());

        assertTrue(resultado.isPresent());
        assertEquals("Casa", resultado.get().getApelido());
    }

    @Test
    void deveAtualizarEndereco() {
        Endereco endereco = criarEndereco();

        endereco.setLogradouro("Rua Nova");
        endereco.setNumero("200");

        Endereco atualizado = enderecoRepository.save(endereco);

        assertEquals("Rua Nova", atualizado.getLogradouro());
        assertEquals("200", atualizado.getNumero());
    }

    @Test
    void deveDeletarEndereco() {
        Endereco endereco = criarEndereco();
        Long id = endereco.getId();

        enderecoRepository.deleteById(id);

        assertFalse(enderecoRepository.findById(id).isPresent());
    }

    @Test
    void deveBuscarEnderecosPorUsuario() {
        Endereco endereco = criarEndereco();

        List<Endereco> resultado =
                enderecoRepository.findByUsuarioId(
                        endereco.getUsuario().getId()
                );

        assertFalse(resultado.isEmpty());
    }

    @Test
    void deveBuscarEnderecoPrincipalDoUsuario() {
        Endereco endereco = criarEndereco();

        Optional<Endereco> resultado =
                enderecoRepository.findByUsuarioIdAndPrincipalTrue(
                        endereco.getUsuario().getId()
                );

        assertTrue(resultado.isPresent());
        assertTrue(resultado.get().isPrincipal());
    }

    @Test
    void deveBuscarEnderecosPorCep() {
        criarEndereco();

        List<Endereco> resultado =
                enderecoRepository.findByCep("58000000");

        assertFalse(resultado.isEmpty());
    }

    @Test
    void deveBuscarEnderecosPorCidade() {
        criarEndereco();

        List<Endereco> resultado =
                enderecoRepository.findByCidadeIgnoreCase("JOÃO PESSOA");

        assertFalse(resultado.isEmpty());
    }

    @Test
    void deveBuscarEnderecosPorUf() {
        criarEndereco();

        List<Endereco> resultado =
                enderecoRepository.findByUfIgnoreCase("pb");

        assertFalse(resultado.isEmpty());
    }

    @Test
    void deveVerificarSeUsuarioPossuiEnderecoPrincipal() {
        Endereco endereco = criarEndereco();

        assertTrue(
                enderecoRepository.existsByUsuarioIdAndPrincipalTrue(
                        endereco.getUsuario().getId()
                )
        );
    }
}
