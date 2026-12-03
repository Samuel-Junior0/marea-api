package br.com.marea.api.dto.pedidoDTOS;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class PedidoRastreioUpdateDTO {

    @NotBlank(message = "O código de rastreio é obrigatório")
    @Size(
            max = 100,
            message = "O código de rastreio deve ter no máximo 100 caracteres")
    private String codigoRastreio;
}
