package br.com.marea.api.dto.CategoriaDTOS;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class CategoriaResponseDTO {
    private Long id;
    private String nome;
    private String slug;
    private String descricao;
    private boolean ativo;
}
