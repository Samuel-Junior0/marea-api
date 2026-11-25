package br.com.marea.api.dto.usuarioDTOS;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@NoArgsConstructor
@Getter
@Setter
public class UsuarioRequestDTO {

    @NotBlank(message = "O nome é obrigatório")
    @Size(min = 3, max = 150,
            message = "O nome deve ter entre 3 e 150 caracteres")
    private String nome;

    @NotBlank(message = "O email é obrigatório")
    @Email(message = "Informe um email válido")
    @Size(max = 150,
            message = "O email deve ter no máximo 150 caracteres")
    private String email;

    @NotBlank(message = "A senha é obrigatória")
    @Size(min = 8, max = 64,
            message = "A senha deve ter entre 8 e 64 caracteres")
    private String senha;

    @Pattern(regexp = "^\\d{11}$",
            message = "O CPF deve conter exatamente 11 números")
    private String cpf;

    @Size(max = 20,
            message = "O telefone deve ter no máximo 20 caracteres")
    private String telefone;
}