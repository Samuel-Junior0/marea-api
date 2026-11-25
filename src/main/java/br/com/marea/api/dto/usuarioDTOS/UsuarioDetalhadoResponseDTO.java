package br.com.marea.api.dto.usuarioDTOS;

import br.com.marea.api.util.enuns.TipoPerfil;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;

@AllArgsConstructor
@Getter
public class UsuarioDetalhadoResponseDTO {
    private Long id;
    private String nome;
    private String email;
    private String cpf;
    private String telefone;
    private TipoPerfil tipoUsuario;
    private boolean ativo;
    private Instant criadoEm;
    private Instant atualizadoEm;
}
