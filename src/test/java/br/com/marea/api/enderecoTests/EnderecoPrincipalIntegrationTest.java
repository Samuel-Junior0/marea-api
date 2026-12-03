package br.com.marea.api.enderecoTests;

import br.com.marea.api.dto.enderecoDTOS.EnderecoRequestDTO;
import br.com.marea.api.dto.enderecoDTOS.EnderecoResponseDTO;
import br.com.marea.api.dto.enderecoDTOS.EnderecoUpdateDTO;
import br.com.marea.api.model.Endereco;
import br.com.marea.api.model.Usuario;
import br.com.marea.api.repository.EnderecoRepository;
import br.com.marea.api.repository.UsuarioRepository;
import br.com.marea.api.service.EnderecoService;
import br.com.marea.api.util.enuns.TipoPerfil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ActiveProfiles("test")
@SpringBootTest
@Transactional
class EnderecoPrincipalIntegrationTest {

    @Autowired
    private EnderecoService enderecoService;

    @Autowired
    private EnderecoRepository enderecoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    private Usuario criarUsuario() {
        Usuario usuario = new Usuario();
        usuario.setNome("Cliente Endereço");
        usuario.setEmail("endereco-" + UUID.randomUUID() + "@teste.com");
        usuario.setSenhaHash("hash");
        usuario.setTipoPerfil(TipoPerfil.CLIENTE);
        usuario.setAtivo(true);
        return usuarioRepository.save(usuario);
    }

    private EnderecoRequestDTO request(String cidade, boolean principal) {
        EnderecoRequestDTO dto = new EnderecoRequestDTO();
        dto.setApelido(cidade);
        dto.setDestinatario("Cliente Endereço");
        dto.setCep("58000000");
        dto.setLogradouro("Rua A");
        dto.setNumero("10");
        dto.setBairro("Centro");
        dto.setCidade(cidade);
        dto.setUf("PB");
        dto.setPrincipal(principal);
        return dto;
    }

    private EnderecoUpdateDTO update(String cidade, boolean principal) {
        EnderecoUpdateDTO dto = new EnderecoUpdateDTO();
        dto.setApelido(cidade);
        dto.setDestinatario("Cliente Endereço");
        dto.setCep("58000000");
        dto.setLogradouro("Rua A");
        dto.setNumero("10");
        dto.setBairro("Centro");
        dto.setCidade(cidade);
        dto.setUf("PB");
        dto.setPrincipal(principal);
        return dto;
    }

    private List<Endereco> enderecos(Usuario usuario) {
        return enderecoRepository.findByUsuarioId(usuario.getId());
    }

    private long principais(Usuario usuario) {
        return enderecos(usuario).stream()
                .filter(endereco -> endereco.isAtivo() && endereco.isPrincipal())
                .count();
    }

    @Test
    void primeiroEnderecoDeveVirarPrincipalAutomaticamente() {
        Usuario usuario = criarUsuario();

        EnderecoResponseDTO resposta = enderecoService.cadastrar(
                usuario.getId(), request("João Pessoa", false));

        assertTrue(resposta.isPrincipal());
        assertEquals(1, principais(usuario));
    }

    @Test
    void segundoEnderecoSemPrincipalNaoDeveRoubarPrincipal() {
        Usuario usuario = criarUsuario();

        EnderecoResponseDTO primeiro = enderecoService.cadastrar(
                usuario.getId(), request("João Pessoa", false));
        EnderecoResponseDTO segundo = enderecoService.cadastrar(
                usuario.getId(), request("Recife", false));

        assertTrue(primeiro.isPrincipal());
        assertFalse(segundo.isPrincipal());
        assertEquals(1, principais(usuario));
    }

    @Test
    void definirPrincipalDeveManterApenasUm() {
        Usuario usuario = criarUsuario();

        EnderecoResponseDTO primeiro = enderecoService.cadastrar(
                usuario.getId(), request("João Pessoa", false));
        EnderecoResponseDTO segundo = enderecoService.cadastrar(
                usuario.getId(), request("Recife", false));

        enderecoService.definirPrincipal(usuario.getId(), segundo.getId());

        assertFalse(enderecoService.buscarPorUsuarioEId(
                usuario.getId(), primeiro.getId()).isPrincipal());
        assertTrue(enderecoService.buscarPorUsuarioEId(
                usuario.getId(), segundo.getId()).isPrincipal());
        assertEquals(1, principais(usuario));
    }

    @Test
    void desativarPrincipalDevePromoverOutroAtivo() {
        Usuario usuario = criarUsuario();

        EnderecoResponseDTO primeiro = enderecoService.cadastrar(
                usuario.getId(), request("João Pessoa", false));
        EnderecoResponseDTO segundo = enderecoService.cadastrar(
                usuario.getId(), request("Recife", false));

        enderecoService.desativar(usuario.getId(), primeiro.getId());

        assertTrue(enderecoService.buscarPorUsuarioEId(
                usuario.getId(), segundo.getId()).isPrincipal());
        assertEquals(1, principais(usuario));
    }

    @Test
    void excluirPrincipalDevePromoverOutroAtivo() {
        Usuario usuario = criarUsuario();

        EnderecoResponseDTO primeiro = enderecoService.cadastrar(
                usuario.getId(), request("João Pessoa", false));
        EnderecoResponseDTO segundo = enderecoService.cadastrar(
                usuario.getId(), request("Recife", false));

        enderecoService.excluir(usuario.getId(), primeiro.getId());

        assertTrue(enderecoService.buscarPorUsuarioEId(
                usuario.getId(), segundo.getId()).isPrincipal());
        assertEquals(1, principais(usuario));
    }

    @Test
    void atualizarPrincipalParaFalseDevePromoverOutroAtivo() {
        Usuario usuario = criarUsuario();

        EnderecoResponseDTO primeiro = enderecoService.cadastrar(
                usuario.getId(), request("João Pessoa", false));
        EnderecoResponseDTO segundo = enderecoService.cadastrar(
                usuario.getId(), request("Recife", false));

        enderecoService.atualizar(
                usuario.getId(), primeiro.getId(), update("João Pessoa", false));

        assertTrue(enderecoService.buscarPorUsuarioEId(
                usuario.getId(), segundo.getId()).isPrincipal());
        assertEquals(1, principais(usuario));
    }

    @Test
    void ativarEnderecoDeveVirarPrincipalQuandoNaoHouverPrincipal() {
        Usuario usuario = criarUsuario();

        EnderecoResponseDTO unico = enderecoService.cadastrar(
                usuario.getId(), request("João Pessoa", false));

        enderecoService.desativar(usuario.getId(), unico.getId());

        assertEquals(0, principais(usuario));

        enderecoService.ativar(usuario.getId(), unico.getId());

        assertTrue(enderecoService.buscarPorUsuarioEId(
                usuario.getId(), unico.getId()).isPrincipal());
        assertEquals(1, principais(usuario));
    }
}
