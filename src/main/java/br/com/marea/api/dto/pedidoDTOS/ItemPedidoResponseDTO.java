package br.com.marea.api.dto.pedidoDTOS;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
public class ItemPedidoResponseDTO {
    private Long id;
    private Long produtoId;
    private String produtoNome;
    private Long variacaoId;
    private String sku;
    private String cor;
    private String tamanho;
    private int quantidade;
    private BigDecimal precoUnitario;
    private BigDecimal subtotal;
}
