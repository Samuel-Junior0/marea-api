package br.com.marea.api.controllerTests;

import br.com.marea.api.controller.RelatorioController;
import br.com.marea.api.dto.relatorioDTOS.CadastroPorDiaDTO;
import br.com.marea.api.dto.relatorioDTOS.ClienteCadastradoDTO;
import br.com.marea.api.dto.relatorioDTOS.LucroPorDiaDTO;
import br.com.marea.api.dto.relatorioDTOS.LucroPorProdutoDTO;
import br.com.marea.api.dto.relatorioDTOS.ProdutoMaisVendidoDTO;
import br.com.marea.api.dto.relatorioDTOS.RelatorioClientesResponseDTO;
import br.com.marea.api.dto.relatorioDTOS.RelatorioLucrosResponseDTO;
import br.com.marea.api.dto.relatorioDTOS.RelatorioVendasResponseDTO;
import br.com.marea.api.dto.relatorioDTOS.ResumoStatusDTO;
import br.com.marea.api.dto.relatorioDTOS.VendaPorDiaDTO;
import br.com.marea.api.service.RelatorioService;
import br.com.marea.api.util.enuns.StatusPedido;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RelatorioController.class)
@AutoConfigureMockMvc(addFilters = false)
class RelatorioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RelatorioService relatorioService;

    private Instant inicio() {
        return Instant.parse("2026-01-01T00:00:00Z");
    }

    private Instant fim() {
        return Instant.parse("2026-01-31T23:59:59Z");
    }

    @Test
    void deveGerarRelatorioDeVendas() throws Exception {
        when(relatorioService.vendas(any(), any(), any())).thenReturn(
                new RelatorioVendasResponseDTO(
                        inicio(),
                        fim(),
                        null,
                        3,
                        5,
                        new BigDecimal("300.00"),
                        new BigDecimal("30.00"),
                        new BigDecimal("15.00"),
                        new BigDecimal("315.00"),
                        new BigDecimal("105.00"),
                        List.of(new ResumoStatusDTO(
                                StatusPedido.PAGO, 3, new BigDecimal("315.00"))),
                        List.of(new VendaPorDiaDTO(
                                LocalDate.parse("2026-01-15"), 3,
                                new BigDecimal("315.00"))),
                        List.of(new ProdutoMaisVendidoDTO(
                                1L, "Vestido", 10L, "SKU-1", 5,
                                new BigDecimal("300.00")))));

        mockMvc.perform(get("/api/relatorios/vendas")
                        .param("inicio", "2026-01-01T00:00:00Z")
                        .param("fim", "2026-01-31T23:59:59Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPedidos").value(3))
                .andExpect(jsonPath("$.receitaTotal").value(315.00))
                .andExpect(jsonPath("$.porStatus[0].status").value("PAGO"))
                .andExpect(jsonPath("$.produtosMaisVendidos[0].sku").value("SKU-1"));
    }

    @Test
    void deveGerarRelatorioDeVendasComStatusEspecifico() throws Exception {
        when(relatorioService.vendas(any(), any(), eq(StatusPedido.CANCELADO)))
                .thenReturn(new RelatorioVendasResponseDTO(
                        inicio(),
                        fim(),
                        StatusPedido.CANCELADO,
                        1,
                        1,
                        new BigDecimal("100.00"),
                        new BigDecimal("10.00"),
                        BigDecimal.ZERO,
                        new BigDecimal("110.00"),
                        new BigDecimal("110.00"),
                        List.of(),
                        List.of(),
                        List.of()));

        mockMvc.perform(get("/api/relatorios/vendas")
                        .param("inicio", "2026-01-01T00:00:00Z")
                        .param("fim", "2026-01-31T23:59:59Z")
                        .param("status", "CANCELADO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusFiltro").value("CANCELADO"));
    }

    @Test
    void deveRejeitarPeriodoInvalido() throws Exception {
        mockMvc.perform(get("/api/relatorios/vendas")
                        .param("inicio", "2026-01-31T00:00:00Z")
                        .param("fim", "2026-01-01T00:00:00Z"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deveGerarRelatorioDeClientes() throws Exception {
        when(relatorioService.clientes(any(), any())).thenReturn(
                new RelatorioClientesResponseDTO(
                        inicio(),
                        fim(),
                        2,
                        10,
                        8,
                        2,
                        List.of(new CadastroPorDiaDTO(
                                LocalDate.parse("2026-01-15"), 2)),
                        List.of(new ClienteCadastradoDTO(
                                1L, "Ana", "ana@teste.com", "11999999999",
                                true, Instant.parse("2026-01-15T10:00:00Z")))));

        mockMvc.perform(get("/api/relatorios/clientes")
                        .param("inicio", "2026-01-01T00:00:00Z")
                        .param("fim", "2026-01-31T23:59:59Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.novosCadastros").value(2))
                .andExpect(jsonPath("$.totalClientes").value(10))
                .andExpect(jsonPath("$.clientes[0].email").value("ana@teste.com"));
    }

    @Test
    void deveGerarRelatorioDeLucros() throws Exception {
        when(relatorioService.lucros(any(), any(), any())).thenReturn(
                new RelatorioLucrosResponseDTO(
                        inicio(),
                        fim(),
                        null,
                        3,
                        5,
                        new BigDecimal("300.00"),
                        new BigDecimal("180.00"),
                        new BigDecimal("15.00"),
                        new BigDecimal("30.00"),
                        new BigDecimal("105.00"),
                        new BigDecimal("35.00"),
                        List.of(new LucroPorProdutoDTO(
                                1L, "Vestido", 10L, "SKU-1", 5,
                                new BigDecimal("300.00"),
                                new BigDecimal("180.00"),
                                new BigDecimal("120.00"))),
                        List.of(new LucroPorDiaDTO(
                                LocalDate.parse("2026-01-15"),
                                new BigDecimal("300.00"),
                                new BigDecimal("180.00"),
                                new BigDecimal("15.00"),
                                new BigDecimal("105.00")))));

        mockMvc.perform(get("/api/relatorios/lucros")
                        .param("inicio", "2026-01-01T00:00:00Z")
                        .param("fim", "2026-01-31T23:59:59Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lucroBruto").value(105.00))
                .andExpect(jsonPath("$.margemBrutaPercentual").value(35.00))
                .andExpect(jsonPath("$.porProduto[0].produtoNome").value("Vestido"));
    }
}
