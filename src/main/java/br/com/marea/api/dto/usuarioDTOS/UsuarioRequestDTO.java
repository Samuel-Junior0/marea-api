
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
            max = 150,
            message = "O nome deve ter entre 3 e 150 caracteres"
    )
    private String nome;

    @NotBlank(message = "O e-mail é obrigatório")
    @Email(message = "Informe um e-mail válido")
    @Size(
            max = 150,
            message = "O e-mail deve ter no máximo 150 caracteres"
    )
    private String email;

    @NotBlank(message = "A senha é obrigatória")
    @Size(
            min = 8,
            max = 64,
            message = "A senha deve ter entre 8 e 64 caracteres"
    )
    private String senha;

    @NotBlank(message = "O CPF é obrigatório")
    @Pattern(
            regexp = "^\\d{11}$",
            message = "O CPF deve conter exatamente 11 números"
    )
    private String cpf;

    @NotBlank(message = "O telefone é obrigatório")
    @Size(
            max = 20,
            message = "O telefone deve ter no máximo 20 caracteres"
    )
    private String telefone;
}
