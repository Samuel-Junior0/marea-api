package br.com.marea.api.dto.cupomDTOS;

import br.com.marea.api.util.enuns.TipoDescontoCupom;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
public class CupomRequestDTO {

    @NotBlank(message = "O código do cupom é obrigatório")
    @Size(max = 40, message = "O código deve ter no máximo 40 caracteres")
    private String codigo;

    @Size(max = 255, message = "A descrição deve ter no máximo 255 caracteres")
    private String descricao;

    @NotNull(message = "O tipo de desconto é obrigatório")
    private TipoDescontoCupom tipoDesconto;

    @NotNull(message = "O valor do desconto é obrigatório")
    @DecimalMin(value = "0.01", message = "O valor do desconto deve ser maior que zero")
    @Digits(integer = 10, fraction = 2,
            message = "O valor deve ter no máximo 10 dígitos inteiros e 2 decimais")
    private BigDecimal valor;

    /**
     * Início opcional da vigência. Quando nulo, o cupom vale a partir da criação.
     */
    private Instant inicioEm;

    @NotNull(message = "O fim da vigência é obrigatório")
    private Instant fimEm;

    /**
     * Limite de usos. Quando nulo, o cupom é ilimitado até o fim da vigência.
     */
    @Min(value = 1, message = "A quantidade máxima de usos deve ser maior que zero")
    private Integer quantidadeMaxima;
}
