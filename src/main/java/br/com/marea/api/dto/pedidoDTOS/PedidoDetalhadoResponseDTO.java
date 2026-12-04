package br.com.marea.api.dto.pedidoDTOS;

import br.com.marea.api.util.enuns.StatusPedido;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Getter
@AllArgsConstructor
public class PedidoDetalhadoResponseDTO {
    private Long id;
    private Long usuarioId;
    private String usuarioNome;
    private Long enderecoId;
    private EnderecoEntregaResponseDTO enderecoEntrega;
    private StatusPedido status;
    private String codigoRastreio;
    private BigDecimal subtotal;
    private BigDecimal frete;
    private BigDecimal desconto;
    private String cupomCodigo;
    private BigDecimal total;
    private List<ItemPedidoResponseDTO> itens;
    private Instant criadoEm;
    private Instant atualizadoEm;
}
