package br.com.marea.api.controllerTests;

import br.com.marea.api.controller.CupomController;
import br.com.marea.api.dto.cupomDTOS.CupomResponseDTO;
import br.com.marea.api.service.CupomService;
import br.com.marea.api.util.enuns.TipoDescontoCupom;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CupomController.class)
@AutoConfigureMockMvc(addFilters = false)
class CupomControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CupomService cupomService;

    private CupomResponseDTO cupom() {
        return new CupomResponseDTO(
                1L,
                "PROMO10",
                "Cupom de teste",
                TipoDescontoCupom.PERCENTUAL,
                new BigDecimal("10.00"),
                Instant.now().minusSeconds(3600),
                Instant.now().plusSeconds(86400),
                100,
                2,
                98,
                true,
                true,
                Instant.now(),
                Instant.now());
    }

    @Test
    void deveCadastrarCupom() throws Exception {
        when(cupomService.cadastrar(any())).thenReturn(cupom());

        mockMvc.perform(post("/api/cupons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "codigo": "PROMO10",
                                  "descricao": "Cupom de teste",
                                  "tipoDesconto": "PERCENTUAL",
                                  "valor": 10.00,
                                  "fimEm": "2099-12-31T23:59:59Z",
                                  "quantidadeMaxima": 100
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location", "http://localhost/api/cupons/1"))
                .andExpect(jsonPath("$.codigo").value("PROMO10"))
                .andExpect(jsonPath("$.tipoDesconto").value("PERCENTUAL"))
                .andExpect(jsonPath("$.usosRestantes").value(98));
    }

    @Test
    void deveRejeitarCupomSemFimDeVigencia() throws Exception {
        mockMvc.perform(post("/api/cupons")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "codigo": "PROMO10",
                                  "tipoDesconto": "PERCENTUAL",
                                  "valor": 10.00
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveListarCuponsComFiltros() throws Exception {
        PageRequest pageable = PageRequest.of(0, 10);

        when(cupomService.listar(
                eq("PROMO"), eq(true), eq(true), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(cupom()), pageable, 1));

        mockMvc.perform(get("/api/cupons")
                        .param("codigo", "PROMO")
                        .param("ativo", "true")
                        .param("vigente", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].codigo").value("PROMO10"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void deveBuscarCupomPorId() throws Exception {
        when(cupomService.buscarPorId(1L)).thenReturn(cupom());

        mockMvc.perform(get("/api/cupons/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.ativo").value(true));
    }

    @Test
    void deveAtualizarCupom() throws Exception {
        when(cupomService.atualizar(eq(1L), any())).thenReturn(cupom());

        mockMvc.perform(put("/api/cupons/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "codigo": "PROMO10",
                                  "tipoDesconto": "PERCENTUAL",
                                  "valor": 10.00,
                                  "fimEm": "2099-12-31T23:59:59Z"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value("PROMO10"));
    }

    @Test
    void deveAtivarEDesativarCupom() throws Exception {
        when(cupomService.ativar(1L)).thenReturn(cupom());
        when(cupomService.desativar(1L)).thenReturn(cupom());

        mockMvc.perform(patch("/api/cupons/1/ativar"))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/cupons/1/desativar"))
                .andExpect(status().isOk());
    }

    @Test
    void deveExcluirCupom() throws Exception {
        mockMvc.perform(delete("/api/cupons/1"))
                .andExpect(status().isNoContent());

        verify(cupomService).excluir(1L);
    }
}
