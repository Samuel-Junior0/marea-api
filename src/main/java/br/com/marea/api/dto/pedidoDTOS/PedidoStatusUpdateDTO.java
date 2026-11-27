package br.com.marea.api.dto.pedidoDTOS;

import br.com.marea.api.util.enuns.StatusPedido;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class PedidoStatusUpdateDTO {

    @NotNull(message = "O status é obrigatório")
    private StatusPedido status;
}
