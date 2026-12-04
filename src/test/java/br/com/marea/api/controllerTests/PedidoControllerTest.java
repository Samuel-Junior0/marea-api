package br.com.marea.api.controllerTests;

import br.com.marea.api.controller.PedidoController;
import br.com.marea.api.dto.pedidoDTOS.EnderecoEntregaResponseDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoDetalhadoResponseDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoResponseDTO;
import br.com.marea.api.exception.RecursoNaoEncontradoException;
import br.com.marea.api.service.PedidoService;
import br.com.marea.api.util.enuns.StatusPedido;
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
                id, 1L, "Ana Silva", 10L,
                new EnderecoEntregaResponseDTO(
                        "Ana Silva", "58000000", "Rua Principal", "100", null,
                        "Centro", "João Pessoa", "PB"),
                status,
                null,
                new BigDecimal("100.00"), new BigDecimal("10.00"),
                BigDecimal.ZERO, null,
                new BigDecimal("110.00"), List.of(), Instant.now(), Instant.now());
    }

    @Test
    void deveCadastrarPedido() throws Exception {
        when(pedidoService.cadastrar(eq(1L), any(), any()))
                .thenReturn(new PedidoResponseDTO(
                        5L, 1L, 10L, StatusPedido.AGUARDANDO_PAGAMENTO,
                        new BigDecimal("100.00"), new BigDecimal("10.00"),
                        BigDecimal.ZERO, null,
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
                        BigDecimal.ZERO, null,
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
        when(pedidoService.listarDetalhadosPorUsuario(
                eq(1L), eq(StatusPedido.PAGO), any()))
                .thenReturn(new PageImpl<>(
                        List.of(pedidoDetalhado(5L, StatusPedido.PAGO)),
                        PageRequest.of(0, 20),
                        1));

        mockMvc.perform(get("/api/usuarios/1/pedidos").param("status", "PAGO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].status").value("PAGO"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(1));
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
    void deveRetornar404ParaPedidoDeOutroUsuario() throws Exception {
        when(pedidoService.buscarDetalhadoPorUsuarioEId(2L, 5L))
                .thenThrow(new RecursoNaoEncontradoException(
                        "Pedido não encontrado com o ID: 5"));

        mockMvc.perform(get("/api/usuarios/2/pedidos/5"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensagem")
                        .value("Pedido não encontrado com o ID: 5"));
    }

    @Test
    void deveListarTodosOsPedidosPorStatus() throws Exception {
        when(pedidoService.listarDetalhados(
                eq(StatusPedido.PAGO), any(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(
                        List.of(pedidoDetalhado(5L, StatusPedido.PAGO)),
                        PageRequest.of(0, 20),
                        1));

        mockMvc.perform(get("/api/pedidos").param("status", "PAGO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].status").value("PAGO"));
    }

    @Test
    void deveAlterarStatusDoPedido() throws Exception {
        when(pedidoService.alterarStatus(eq(5L), any()))
                .thenReturn(new PedidoResponseDTO(
                        5L, 1L, 10L, StatusPedido.PAGO,
                        new BigDecimal("100.00"), new BigDecimal("10.00"),
                        BigDecimal.ZERO, null,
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
    void deveRegistrarCodigoDeRastreio() throws Exception {
        when(pedidoService.alterarRastreio(eq(5L), any()))
                .thenReturn(new PedidoDetalhadoResponseDTO(
                        5L, 1L, "Ana Silva", 10L,
                        new EnderecoEntregaResponseDTO(
                                "Ana Silva", "58000000", "Rua Principal", "100",
                                null, "Centro", "João Pessoa", "PB"),
                        StatusPedido.PAGO, "BR123456789",
                        new BigDecimal("100.00"), new BigDecimal("10.00"),
                        BigDecimal.ZERO, null,
                        new BigDecimal("110.00"), List.of(),
                        Instant.now(), Instant.now()));

        mockMvc.perform(patch("/api/pedidos/5/rastreio")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "codigoRastreio": "BR123456789" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoRastreio").value("BR123456789"));
    }

    @Test
    void deveExcluirPedido() throws Exception {
        mockMvc.perform(delete("/api/pedidos/5"))
                .andExpect(status().isNoContent());
    }
}
