package br.com.marea.api.dto.relatorioDTOS;

import br.com.marea.api.util.enuns.StatusPedido;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Getter
@AllArgsConstructor
public class RelatorioLucrosResponseDTO {
    private Instant inicio;
    private Instant fim;
    private StatusPedido statusFiltro;
    private long totalPedidos;
    private long totalItens;
    private BigDecimal receitaItens;
    private BigDecimal custoItens;
    private BigDecimal descontos;
    private BigDecimal freteArrecadado;
    private BigDecimal lucroBruto;
    private BigDecimal margemBrutaPercentual;
    private List<LucroPorProdutoDTO> porProduto;
    private List<LucroPorDiaDTO> porDia;
}
