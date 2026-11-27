package br.com.marea.api.dto.produtoDTOS;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@AllArgsConstructor
public class ProdutoDetalhadoResponseDTO {
    private Long id;
    private Long categoriaId;
    private String categoriaNome;
    private String nome;
    private String slug;
    private String descricao;
    private BigDecimal preco;
    private int estoque;
    private String imagemUrl;
    private boolean ativo;
    private Instant criadoEm;
    private Instant atualizadoEm;
}
