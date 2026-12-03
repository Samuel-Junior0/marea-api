package br.com.marea.api.dto.produtoDTOS;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@AllArgsConstructor
public class ProdutoResponseDTO {
    private Long id;
    private Long categoriaId;
    private String nome;
    private String slug;
    private String descricao;
    private BigDecimal preco;
    private int estoque;
    private String imagemUrl;
    private String guiaMedidas;
    private boolean ativo;
    private boolean publicado;
    private List<ProdutoVariacaoResponseDTO> variacoes;
}
