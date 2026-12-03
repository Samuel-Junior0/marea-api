package br.com.marea.api.dto.usuarioDTOS;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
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
    @Size(
            min = 8,
            max = 64,
            message = "A senha deve ter entre 8 e 64 caracteres"
    )
    @Pattern(
            regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,64}$",
            message = "A senha deve conter ao menos uma letra e um número"
    )
    private String novaSenha;

    @NotBlank(message = "A confirmação da senha é obrigatória")
    @Size(min = 8, max = 64)
    private String confirmarSenha;
}
