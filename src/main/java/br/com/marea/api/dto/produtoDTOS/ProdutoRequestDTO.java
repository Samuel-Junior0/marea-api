package br.com.marea.api.dto.produtoDTOS;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class ProdutoRequestDTO {

    @NotNull(message = "A categoria é obrigatória")
    private Long categoriaId;

    @NotBlank(message = "O nome do produto é obrigatório")
    @Size(max = 160, message = "O nome deve ter no máximo 160 caracteres")
    private String nome;

    @NotBlank(message = "O slug é obrigatório")
    @Size(max = 180, message = "O slug deve ter no máximo 180 caracteres")
    private String slug;

    @Size(max = 5000, message = "A descrição deve ter no máximo 5000 caracteres")
    private String descricao;

    @NotNull(message = "O preço é obrigatório")
    @DecimalMin(value = "0.00", message = "O preço não pode ser negativo")
    @Digits(integer = 10, fraction = 2, message = "O preço deve ter no máximo 10 dígitos inteiros e 2 decimais")
    private BigDecimal preco;

    /**
     * Custo interno do produto, usado apenas no relatório de lucros.
     * Não é devolvido nas respostas do catálogo.
     */
    @DecimalMin(value = "0.00", message = "O custo não pode ser negativo")
    @Digits(integer = 10, fraction = 2, message = "O custo deve ter no máximo 10 dígitos inteiros e 2 decimais")
    private BigDecimal precoCusto;

    @Size(max = 500, message = "A URL da imagem deve ter no máximo 500 caracteres")
    private String imagemUrl;

    @Size(max = 5000, message = "O guia de medidas deve ter no máximo 5000 caracteres")
    private String guiaMedidas;

    private List<@Valid ProdutoVariacaoRequestDTO> variacoes;
}
