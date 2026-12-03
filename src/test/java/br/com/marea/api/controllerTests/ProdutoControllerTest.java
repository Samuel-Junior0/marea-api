package br.com.marea.api.controllerTests;

import br.com.marea.api.controller.ProdutoController;
import br.com.marea.api.dto.produtoDTOS.ProdutoDetalhadoResponseDTO;
import br.com.marea.api.dto.produtoDTOS.ProdutoResponseDTO;
import br.com.marea.api.exception.RecursoNaoEncontradoException;
import br.com.marea.api.service.ProdutoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProdutoController.class)
@AutoConfigureMockMvc(addFilters = false)
class ProdutoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProdutoService produtoService;

    private ProdutoDetalhadoResponseDTO produtoDetalhado(Long id, boolean ativo) {
        return new ProdutoDetalhadoResponseDTO(
                id, 2L, "Roupas", "Camiseta", "camiseta", "Camiseta de algodão",
                new BigDecimal("49.90"), 10, null, "Guia",
                ativo, true, List.of(),
                Instant.now(), Instant.now());
    }

    @Test
    void deveCadastrarProduto() throws Exception {
        when(produtoService.cadastrar(any()))
                .thenReturn(new ProdutoResponseDTO(
                        1L, 2L, "Camiseta", "camiseta", null,
                        new BigDecimal("49.90"), 10, null, "Guia",
                        true, true, List.of()));

        mockMvc.perform(post("/api/produtos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoriaId": 2,
                                  "nome": "Camiseta",
                                  "slug": "camiseta",
                                  "preco": 49.90,
                                  "variacoes": [
                                    {
                                      "cor": "Padrão",
                                      "tamanho": "Único",
                                      "sku": "SKU-1",
                                      "estoque": 10
                                    }
                                  ]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/produtos/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.preco").value(49.90));
    }

    @Test
    void deveRecusarProdutoComPrecoNegativo() throws Exception {
        mockMvc.perform(post("/api/produtos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoriaId": 2,
                                  "nome": "Camiseta",
                                  "slug": "camiseta",
                                  "preco": -1.00,
                                  "variacoes": [
                                    {
                                      "cor": "Padrão",
                                      "tamanho": "Único",
                                      "sku": "SKU-1",
                                      "estoque": 10
                                    }
                                  ]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos", hasSize(1)))
                .andExpect(jsonPath("$.campos[0].campo").value("preco"));
    }

    @Test
    void deveBuscarProdutoPorSlug() throws Exception {
        when(produtoService.buscarDetalhadoPublicoPorSlug("camiseta"))
                .thenReturn(produtoDetalhado(1L, true));

        mockMvc.perform(get("/api/produtos/slug/camiseta"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slug").value("camiseta"))
                .andExpect(jsonPath("$.categoriaNome").value("Roupas"));
    }

    @Test
    void deveRetornar404QuandoProdutoNaoExistir() throws Exception {
        when(produtoService.buscarDetalhadoPublicoPorId(99L))
                .thenThrow(new RecursoNaoEncontradoException(
                        "Produto não encontrado com o ID: 99"));

        mockMvc.perform(get("/api/produtos/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void deveRecusarFiltroDePrecoIncompleto() throws Exception {
        mockMvc.perform(get("/api/produtos").param("precoMin", "10.00"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem")
                        .value("Informe os dois preços do filtro (mínimo e máximo)"));
    }

    @Test
    void deveListarProdutosComFiltrosCombinados() throws Exception {
        when(produtoService.listarPublicosDetalhados())
                .thenReturn(List.of(
                        produtoDetalhado(1L, true),
                        produtoDetalhado(2L, false)));

        mockMvc.perform(get("/api/produtos")
                        .param("precoMin", "10.00")
                        .param("precoMax", "100.00")
                        .param("ativo", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].ativo").value(true));
    }

    @Test
    void deveExcluirProduto() throws Exception {
        mockMvc.perform(delete("/api/produtos/1"))
                .andExpect(status().isNoContent());
    }
}
