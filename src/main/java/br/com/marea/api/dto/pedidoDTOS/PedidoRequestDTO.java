package br.com.marea.api.dto.pedidoDTOS;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class PedidoRequestDTO {

    @NotNull(message = "O endereço é obrigatório")
    private Long enderecoId;

    @DecimalMin(value = "0.00", message = "O frete não pode ser negativo")
    @Digits(integer = 10, fraction = 2, message = "O frete deve ter no máximo 10 dígitos inteiros e 2 decimais")
    private BigDecimal frete;

    @Size(max = 40, message = "O código do cupom deve ter no máximo 40 caracteres")
    private String cupomCodigo;

    @NotEmpty(message = "O pedido deve conter ao menos um item")
    private List<@Valid ItemPedidoRequestDTO> itens;
}
