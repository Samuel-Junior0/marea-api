package br.com.marea.api.dto.relatorioDTOS;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
public class LucroPorProdutoDTO {
    private Long produtoId;
    private String produtoNome;
    private Long variacaoId;
    private String sku;
    private long quantidade;
    private BigDecimal receita;
    private BigDecimal custo;
    private BigDecimal lucro;
}
