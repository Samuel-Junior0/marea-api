package br.com.marea.api.controllerTests;

import br.com.marea.api.controller.UsuarioController;
import br.com.marea.api.dto.usuarioDTOS.UsuarioDetalhadoResponseDTO;
import br.com.marea.api.dto.usuarioDTOS.UsuarioResponseDTO;
import br.com.marea.api.exception.RecursoNaoEncontradoException;
import br.com.marea.api.security.RateLimitService;
import br.com.marea.api.service.UsuarioService;
import br.com.marea.api.util.enuns.TipoPerfil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UsuarioController.class)
@AutoConfigureMockMvc(addFilters = false)
class UsuarioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsuarioService usuarioService;

    @MockitoBean
    private RateLimitService rateLimitService;

    private UsuarioDetalhadoResponseDTO usuarioDetalhado(Long id, boolean ativo) {
        return new UsuarioDetalhadoResponseDTO(
                id, "Ana Silva", "ana@exemplo.com", null, "11999999999",
                TipoPerfil.CLIENTE, ativo, Instant.now(), Instant.now());
    }

    @Test
    void deveCadastrarCliente() throws Exception {
        when(usuarioService.cadastrarCliente(any()))
                .thenReturn(new UsuarioResponseDTO(
                        1L, "Ana Silva", "ana@exemplo.com", TipoPerfil.CLIENTE, true));

        mockMvc.perform(post("/api/usuarios/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Ana Silva",
                                  "email": "ana@exemplo.com",
                                  "senha": "Senha12345"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/usuarios/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.tipoPerfil").value("CLIENTE"));
    }

    @Test
    void deveRecusarCadastroComCamposInvalidos() throws Exception {
        mockMvc.perform(post("/api/usuarios/clientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "  ",
                                  "email": "invalido",
                                  "senha": "123"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.campos[0].campo").exists());
    }

    @Test
    void deveBuscarUsuarioPorId() throws Exception {
        when(usuarioService.buscarDetalhadoPorId(1L)).thenReturn(usuarioDetalhado(1L, true));

        mockMvc.perform(get("/api/usuarios/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nome").value("Ana Silva"));
    }

    @Test
    void deveRetornar404QuandoUsuarioNaoExistir() throws Exception {
        when(usuarioService.buscarDetalhadoPorId(99L))
                .thenThrow(new RecursoNaoEncontradoException(
                        "Usuário não encontrado com o ID: 99"));

        mockMvc.perform(get("/api/usuarios/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.caminho").value("/api/usuarios/99"));
    }

    @Test
    void deveListarUsuariosSemFiltros() throws Exception {
        when(usuarioService.listarDetalhados(
                any(), any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(
                        List.of(usuarioDetalhado(1L, true), usuarioDetalhado(2L, false)),
                        PageRequest.of(0, 20),
                        2));

        mockMvc.perform(get("/api/usuarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void deveFiltrarUsuariosPorNomeEPeriodo() throws Exception {
        when(usuarioService.listarDetalhados(
                any(), any(), any(), any(), any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(
                        List.of(usuarioDetalhado(1L, true)),
                        PageRequest.of(0, 20),
                        1));

        mockMvc.perform(get("/api/usuarios")
                        .param("nome", "ana")
                        .param("criadoDe", "2026-01-01T00:00:00Z")
                        .param("criadoAte", "2026-12-31T23:59:59Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)));
    }

    @Test
    void deveRecusarPeriodoIncompleto() throws Exception {
        mockMvc.perform(get("/api/usuarios").param("criadoDe", "2026-01-01T00:00:00Z"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem")
                        .value("Informe as duas datas do período (início e fim)"));
    }

    @Test
    void deveDesativarUsuario() throws Exception {
        when(usuarioService.desativarUsuario(1L))
                .thenReturn(new UsuarioResponseDTO(
                        1L, "Ana Silva", "ana@exemplo.com", TipoPerfil.CLIENTE, false));

        mockMvc.perform(patch("/api/usuarios/1/desativar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));
    }

    @Test
    void deveAtivarUsuario() throws Exception {
        when(usuarioService.ativarUsuario(1L))
                .thenReturn(new UsuarioResponseDTO(
                        1L, "Ana Silva", "ana@exemplo.com", TipoPerfil.CLIENTE, true));

        mockMvc.perform(patch("/api/usuarios/1/ativar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(true));
    }

    @Test
    void deveAlterarSenhaComSucesso() throws Exception {
        mockMvc.perform(patch("/api/usuarios/1/senha")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "senhaAtual": "senhaAtual1",
                                  "novaSenha": "novaSenha1",
                                  "confirmarSenha": "novaSenha1"
                                }
                                """))
                .andExpect(status().isNoContent());
    }
}
