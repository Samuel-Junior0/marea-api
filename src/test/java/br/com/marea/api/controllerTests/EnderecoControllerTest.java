package br.com.marea.api.controllerTests;

import br.com.marea.api.controller.EnderecoController;
import br.com.marea.api.dto.enderecoDTOS.EnderecoDetalhadoResponseDTO;
import br.com.marea.api.dto.enderecoDTOS.EnderecoResponseDTO;
import br.com.marea.api.exception.RecursoNaoEncontradoException;
import br.com.marea.api.service.EnderecoService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EnderecoController.class)
@AutoConfigureMockMvc(addFilters = false)
class EnderecoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EnderecoService enderecoService;

    private EnderecoDetalhadoResponseDTO enderecoDetalhado(
            Long id, String cidade, String uf, boolean ativo) {

        return new EnderecoDetalhadoResponseDTO(
                id, "Casa", "Ana Silva", "12345678", "Rua A", "10", null,
                "Centro", cidade, uf, false, ativo, Instant.now(), Instant.now());
    }

    @Test
    void deveCadastrarEndereco() throws Exception {
        when(enderecoService.cadastrar(eq(1L), any()))
                .thenReturn(new EnderecoResponseDTO(
                        10L, "Casa", "Ana Silva", "12345678", "Rua A", "10", null,
                        "Centro", "São Paulo", "SP", false));

        mockMvc.perform(post("/api/usuarios/1/enderecos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "apelido": "Casa",
                                  "destinatario": "Ana Silva",
                                  "cep": "12345678",
                                  "logradouro": "Rua A",
                                  "numero": "10",
                                  "bairro": "Centro",
                                  "cidade": "São Paulo",
                                  "uf": "SP"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location", "http://localhost/api/usuarios/1/enderecos/10"))
                .andExpect(jsonPath("$.id").value(10));
    }

    @Test
    void deveListarEnderecosComFiltros() throws Exception {
        when(enderecoService.listarDetalhados(
                eq(1L), any(), any(), any(), eq("SP"),
                any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(
                        List.of(enderecoDetalhado(10L, "São Paulo", "SP", true)),
                        PageRequest.of(0, 20),
                        1));

        mockMvc.perform(get("/api/usuarios/1/enderecos").param("uf", "SP"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].uf").value("SP"));
    }

    @Test
    void deveRecusarCepInvalidoNoFiltro() throws Exception {
        mockMvc.perform(get("/api/usuarios/1/enderecos").param("cep", "123"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem")
                        .value("O CEP deve conter exatamente 8 números"));
    }

    @Test
    void deveBuscarEnderecoPrincipal() throws Exception {
        when(enderecoService.buscarPrincipalPorUsuario(1L))
                .thenReturn(new EnderecoResponseDTO(
                        10L, "Casa", "Ana Silva", "12345678", "Rua A", "10", null,
                        "Centro", "São Paulo", "SP", true));

        mockMvc.perform(get("/api/usuarios/1/enderecos/principal"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.principal").value(true));
    }

    @Test
    void deveRetornar404QuandoEnderecoNaoExistir() throws Exception {
        when(enderecoService.buscarDetalhadoPorId(1L, 99L))
                .thenThrow(new RecursoNaoEncontradoException(
                        "Endereço não encontrado com o ID: 99"));

        mockMvc.perform(get("/api/usuarios/1/enderecos/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void deveExcluirEndereco() throws Exception {
        mockMvc.perform(delete("/api/usuarios/1/enderecos/10"))
                .andExpect(status().isNoContent());
    }
}
