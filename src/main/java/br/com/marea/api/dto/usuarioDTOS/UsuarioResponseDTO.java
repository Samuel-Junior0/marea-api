package br.com.marea.api.dto.usuarioDTOS;

import br.com.marea.api.util.enuns.TipoPerfil;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class UsuarioResponseDTO {

    private Long id;
    private String nome;
    private String email;
    private TipoPerfil tipoUsuario;
    private boolean ativo;
}
