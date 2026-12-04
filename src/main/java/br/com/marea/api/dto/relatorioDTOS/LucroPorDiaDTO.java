package br.com.marea.api.dto.relatorioDTOS;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@AllArgsConstructor
public class LucroPorDiaDTO {
    private LocalDate data;
    private BigDecimal receita;
    private BigDecimal custo;
    private BigDecimal descontos;
    private BigDecimal lucro;
}
