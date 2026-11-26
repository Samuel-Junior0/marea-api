package br.com.marea.api.dto.usuarioDTOS;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UsuarioAlterarSenhaDTO {

    @NotBlank(message = "A senha atual é obrigatória")
    private String senhaAtual;

    @NotBlank(message = "A nova senha é obrigatória")
    @Size(min = 8, max = 64)
    private String novaSenha;

    @NotBlank(message = "A confirmação da senha é obrigatória")
    @Size(min = 8, max = 64)
    private String confirmarSenha;
}
