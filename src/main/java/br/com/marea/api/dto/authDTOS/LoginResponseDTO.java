package br.com.marea.api.dto.authDTOS;

import br.com.marea.api.dto.usuarioDTOS.UsuarioDetalhadoResponseDTO;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;

@Getter
@AllArgsConstructor
public class LoginResponseDTO {

    private String token;
    private String tipo;
    private Instant expiraEm;
    private UsuarioDetalhadoResponseDTO usuario;
}
