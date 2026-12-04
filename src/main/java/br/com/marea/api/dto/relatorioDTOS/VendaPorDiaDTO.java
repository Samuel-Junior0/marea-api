package br.com.marea.api.dto.relatorioDTOS;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@AllArgsConstructor
public class VendaPorDiaDTO {
    private LocalDate data;
    private long pedidos;
    private BigDecimal receita;
}
