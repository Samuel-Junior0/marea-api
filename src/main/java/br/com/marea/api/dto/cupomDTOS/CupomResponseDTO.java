package br.com.marea.api.dto.cupomDTOS;

import br.com.marea.api.util.enuns.TipoDescontoCupom;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@AllArgsConstructor
public class CupomResponseDTO {
    private Long id;
    private String codigo;
    private String descricao;
    private TipoDescontoCupom tipoDesconto;
    private BigDecimal valor;
    private Instant inicioEm;
    private Instant fimEm;
    private Integer quantidadeMaxima;
    private int quantidadeUsada;
    private Integer usosRestantes;
    private boolean ativo;
    private boolean vigente;
    private Instant criadoEm;
    private Instant atualizadoEm;
}
