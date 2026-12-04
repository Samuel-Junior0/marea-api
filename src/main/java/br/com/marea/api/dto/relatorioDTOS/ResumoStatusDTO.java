package br.com.marea.api.dto.relatorioDTOS;

import br.com.marea.api.util.enuns.StatusPedido;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
public class ResumoStatusDTO {
    private StatusPedido status;
    private long pedidos;
    private BigDecimal receita;
}
