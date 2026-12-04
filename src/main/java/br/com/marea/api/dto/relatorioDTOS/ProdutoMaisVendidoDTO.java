package br.com.marea.api.dto.relatorioDTOS;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
public class ProdutoMaisVendidoDTO {
    private Long produtoId;
    private String produtoNome;
    private Long variacaoId;
    private String sku;
    private long quantidade;
    private BigDecimal receita;
}
