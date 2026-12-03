
package br.com.marea.api.dto.usuarioDTOS;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@Getter
@Setter
public class UsuarioRequestDTO {

    @NotBlank(message = "O nome é obrigatório")
    @Size(
            min = 3,
            max = 120,
            message = "O nome deve ter entre 3 e 120 caracteres"
    )
    private String nome;

    @NotBlank(message = "O e-mail é obrigatório")
    @Email(message = "Informe um e-mail válido")
    @Size(
            max = 160,
            message = "O e-mail deve ter no máximo 160 caracteres"
    )
    private String email;

    @NotBlank(message = "A senha é obrigatória")
    @Size(
            min = 8,
            max = 64,
            message = "A senha deve ter entre 8 e 64 caracteres"
    )
    @Pattern(
            regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,64}$",
            message = "A senha deve conter ao menos uma letra e um número"
    )
    private String senha;

    @Pattern(
            regexp = "^$|^\\d{11}$",
            message = "O CPF deve conter exatamente 11 números"
    )
    private String cpf;

    @Size(
            max = 20,
            message = "O telefone deve ter no máximo 20 caracteres"
    )
    private String telefone;
}
