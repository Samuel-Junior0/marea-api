package br.com.marea.api.controllerTests;

import br.com.marea.api.controller.CategoriaController;
import br.com.marea.api.dto.CategoriaDTOS.CategoriaDetalhadaResponseDTO;
import br.com.marea.api.dto.CategoriaDTOS.CategoriaResponseDTO;
import br.com.marea.api.exception.InformacaoJaCadastradaException;
import br.com.marea.api.exception.RecursoNaoEncontradoException;
import br.com.marea.api.service.CategoriaService;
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

@WebMvcTest(CategoriaController.class)
@AutoConfigureMockMvc(addFilters = false)
class CategoriaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoriaService categoriaService;

    private CategoriaDetalhadaResponseDTO categoriaDetalhada(Long id, boolean ativo) {
        return new CategoriaDetalhadaResponseDTO(
                id, "Roupas", "roupas", "Categoria de roupas", ativo,
                Instant.now(), Instant.now());
    }

    @Test
    void deveCadastrarCategoria() throws Exception {
        when(categoriaService.cadastrar(any()))
                .thenReturn(new CategoriaResponseDTO(1L, "Roupas", "roupas", null, true));

        mockMvc.perform(post("/api/categorias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Roupas",
                                  "slug": "roupas"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/categorias/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.slug").value("roupas"));
    }

    @Test
    void deveRetornar409QuandoCategoriaJaExistir() throws Exception {
        when(categoriaService.cadastrar(any()))
                .thenThrow(new InformacaoJaCadastradaException(
                        "Este nome de categoria já está cadastrado"));

        mockMvc.perform(post("/api/categorias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nome": "Roupas",
                                  "slug": "roupas"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void deveBuscarCategoriaPorId() throws Exception {
        when(categoriaService.buscarDetalhadaPublicaPorId(1L))
                .thenReturn(categoriaDetalhada(1L, true));

        mockMvc.perform(get("/api/categorias/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Roupas"));
    }

    @Test
    void deveBuscarCategoriaPorSlug() throws Exception {
        when(categoriaService.buscarDetalhadaPublicaPorSlug("roupas"))
                .thenReturn(categoriaDetalhada(1L, true));

        mockMvc.perform(get("/api/categorias/slug/roupas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("roupas"));
    }

    @Test
    void deveRetornar404QuandoCategoriaNaoExistir() throws Exception {
        when(categoriaService.buscarDetalhadaPublicaPorId(99L))
                .thenThrow(new RecursoNaoEncontradoException(
                        "Categoria não encontrada com o ID: 99"));

        mockMvc.perform(get("/api/categorias/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void deveListarCategoriasAtivas() throws Exception {
        when(categoriaService.listarDetalhadas(
                eq(true), any(), eq(true), any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(
                        List.of(categoriaDetalhada(1L, true)),
                        PageRequest.of(0, 20),
                        1));

        mockMvc.perform(get("/api/categorias").param("ativo", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].ativo").value(true))
                .andExpect(jsonPath("$.page").value(0));
    }

    @Test
    void deveExcluirCategoria() throws Exception {
        mockMvc.perform(delete("/api/categorias/1"))
                .andExpect(status().isNoContent());
    }
}
