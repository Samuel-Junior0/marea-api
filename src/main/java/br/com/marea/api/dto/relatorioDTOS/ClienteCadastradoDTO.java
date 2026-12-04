package br.com.marea.api.dto.relatorioDTOS;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;

@Getter
@AllArgsConstructor
public class ClienteCadastradoDTO {
    private Long id;
    private String nome;
    private String email;
    private String telefone;
    private boolean ativo;
    private Instant criadoEm;
}
