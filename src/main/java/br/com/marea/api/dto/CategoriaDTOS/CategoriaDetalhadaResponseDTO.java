package br.com.marea.api.dto.CategoriaDTOS;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;

@Getter
@AllArgsConstructor
public class CategoriaDetalhadaResponseDTO {
    private Long id;
    private String nome;
    private String slug;
    private String descricao;
    private boolean ativo;
    private Instant criadoEm;
    private Instant atualizadoEm;
}
