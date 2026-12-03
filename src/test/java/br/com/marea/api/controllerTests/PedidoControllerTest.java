package br.com.marea.api.controllerTests;

import br.com.marea.api.controller.PedidoController;
import br.com.marea.api.dto.pedidoDTOS.PedidoDetalhadoResponseDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoResponseDTO;
import br.com.marea.api.service.PedidoService;
import br.com.marea.api.util.enuns.StatusPedido;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PedidoController.class)
@AutoConfigureMockMvc(addFilters = false)
class PedidoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PedidoService pedidoService;

    private PedidoDetalhadoResponseDTO pedidoDetalhado(Long id, StatusPedido status) {
        return new PedidoDetalhadoResponseDTO(
                id, 1L, "Ana Silva", 10L, status,
                new BigDecimal("100.00"), new BigDecimal("10.00"),
                new BigDecimal("110.00"), List.of(), Instant.now(), Instant.now());
    }

    @Test
    void deveCadastrarPedido() throws Exception {
        when(pedidoService.cadastrar(eq(1L), any(), any()))
                .thenReturn(new PedidoResponseDTO(
                        5L, 1L, 10L, StatusPedido.AGUARDANDO_PAGAMENTO,
                        new BigDecimal("100.00"), new BigDecimal("10.00"),
                        new BigDecimal("110.00")));

        mockMvc.perform(post("/api/usuarios/1/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "enderecoId": 10,
                                  "frete": 10.00,
                                  "itens": [
                                    { "variacaoId": 1, "quantidade": 2 }
                                  ]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location", "http://localhost/api/usuarios/1/pedidos/5"))
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.status").value("AGUARDANDO_PAGAMENTO"));
    }

    @Test
    void deveEncaminharIdempotencyKey() throws Exception {
        when(pedidoService.cadastrar(eq(1L), any(), eq("chave-123")))
                .thenReturn(new PedidoResponseDTO(
                        5L, 1L, 10L, StatusPedido.AGUARDANDO_PAGAMENTO,
                        new BigDecimal("100.00"), new BigDecimal("10.00"),
                        new BigDecimal("110.00")));

        mockMvc.perform(post("/api/usuarios/1/pedidos")
                        .header("Idempotency-Key", "chave-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "enderecoId": 10,
                                  "itens": [
                                    { "variacaoId": 1, "quantidade": 2 }
                                  ]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5));
    }

    @Test
    void deveRecusarPedidoSemItens() throws Exception {
        mockMvc.perform(post("/api/usuarios/1/pedidos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "enderecoId": 10,
                                  "itens": []
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos[0].campo").value("itens"));
    }

    @Test
    void deveListarPedidosDoUsuarioFiltrandoPorStatus() throws Exception {
        when(pedidoService.filtrarDetalhadosPorUsuario(1L))
                .thenReturn(List.of(
                        pedidoDetalhado(5L, StatusPedido.PAGO),
                        pedidoDetalhado(6L, StatusPedido.CANCELADO)));

        mockMvc.perform(get("/api/usuarios/1/pedidos").param("status", "PAGO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("PAGO"));
    }

    @Test
    void deveBuscarPedidoDetalhadoDoUsuario() throws Exception {
        when(pedidoService.buscarDetalhadoPorUsuarioEId(1L, 5L))
                .thenReturn(pedidoDetalhado(5L, StatusPedido.PAGO));

        mockMvc.perform(get("/api/usuarios/1/pedidos/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.usuarioNome").value("Ana Silva"));
    }

    @Test
    void deveListarTodosOsPedidosPorStatus() throws Exception {
        when(pedidoService.filtrarDetalhadosPorStatus(StatusPedido.PAGO))
                .thenReturn(List.of(pedidoDetalhado(5L, StatusPedido.PAGO)));

        mockMvc.perform(get("/api/pedidos").param("status", "PAGO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void deveAlterarStatusDoPedido() throws Exception {
        when(pedidoService.alterarStatus(eq(5L), any()))
                .thenReturn(new PedidoResponseDTO(
                        5L, 1L, 10L, StatusPedido.PAGO,
                        new BigDecimal("100.00"), new BigDecimal("10.00"),
                        new BigDecimal("110.00")));

        mockMvc.perform(patch("/api/pedidos/5/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "PAGO" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAGO"));
    }

    @Test
    void deveExcluirPedido() throws Exception {
        mockMvc.perform(delete("/api/pedidos/5"))
                .andExpect(status().isNoContent());
    }
}
