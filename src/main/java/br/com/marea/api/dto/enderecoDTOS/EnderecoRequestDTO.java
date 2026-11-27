package br.com.marea.api.dto.enderecoDTOS;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class EnderecoRequestDTO {

    @Size(max = 50, message = "O apelido deve ter no máximo 50 caracteres")
    private String apelido;

    @NotBlank(message = "O nome do destinatário é obrigatório")
    @Size(max = 120, message = "O destinatário deve ter no máximo 120 caracteres")
    private String destinatario;

    @NotBlank(message = "O CEP é obrigatório")
    @Pattern(
            regexp = "^\\d{8}$",
            message = "O CEP deve conter exatamente 8 números")
    private String cep;

    @NotBlank(message = "O logradouro é obrigatório")
    @Size(max = 160, message = "O logradouro deve ter no máximo 160 caracteres")
    private String logradouro;

    @NotBlank(message = "O número é obrigatório")
    @Size(max = 20, message = "O número deve ter no máximo 20 caracteres")
    private String numero;

    @Size(max = 100, message = "O complemento deve ter no máximo 100 caracteres")
    private String complemento;

    @NotBlank(message = "O bairro é obrigatório")
    @Size(max = 100, message = "O bairro deve ter no máximo 100 caracteres")
    private String bairro;

    @NotBlank(message = "A cidade é obrigatória")
    @Size(max = 100, message = "A cidade deve ter no máximo 100 caracteres")
    private String cidade;

    @NotBlank(message = "O estado é obrigatório")
    @Pattern(
            regexp = "^[A-Za-z]{2}$",
            message = "Informe uma UF válida com 2 letras"
    )
    private String uf;

    private boolean principal;
}
