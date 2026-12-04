package br.com.marea.api.dto.relatorioDTOS;

import br.com.marea.api.util.enuns.StatusPedido;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Getter
@AllArgsConstructor
public class RelatorioVendasResponseDTO {
    private Instant inicio;
    private Instant fim;
    private StatusPedido statusFiltro;
    private long totalPedidos;
    private long totalItens;
    private BigDecimal subtotal;
    private BigDecimal frete;
    private BigDecimal descontos;
    private BigDecimal receitaTotal;
    private BigDecimal ticketMedio;
    private List<ResumoStatusDTO> porStatus;
    private List<VendaPorDiaDTO> porDia;
    private List<ProdutoMaisVendidoDTO> produtosMaisVendidos;
}
