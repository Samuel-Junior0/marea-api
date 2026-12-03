package br.com.marea.api.dto.produtoDTOS;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class ProdutoVariacaoResponseDTO {
    private Long id;
    private String cor;
    private String tamanho;
    private String sku;
    private int estoque;
    private boolean ativo;
}
