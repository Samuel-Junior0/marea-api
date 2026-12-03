package br.com.marea.api.dto.produtoDTOS;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ProdutoVariacaoRequestDTO {

    private Long id;

    @NotBlank(message = "A cor da variação é obrigatória")
    @Size(max = 50, message = "A cor deve ter no máximo 50 caracteres")
    private String cor;

    @NotBlank(message = "O tamanho da variação é obrigatório")
    @Size(max = 20, message = "O tamanho deve ter no máximo 20 caracteres")
    private String tamanho;

    @NotBlank(message = "O SKU da variação é obrigatório")
    @Size(max = 80, message = "O SKU deve ter no máximo 80 caracteres")
    private String sku;

    @NotNull(message = "O estoque da variação é obrigatório")
    @Min(value = 0, message = "O estoque não pode ser negativo")
    private Integer estoque;
}
