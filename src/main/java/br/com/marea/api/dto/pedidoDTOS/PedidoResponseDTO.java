package br.com.marea.api.dto.pedidoDTOS;

import br.com.marea.api.util.enuns.StatusPedido;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
public class PedidoResponseDTO {
    private Long id;
    private Long usuarioId;
    private Long enderecoId;
    private StatusPedido status;
    private BigDecimal subtotal;
    private BigDecimal frete;
    private BigDecimal desconto;
    private String cupomCodigo;
    private BigDecimal total;
}
