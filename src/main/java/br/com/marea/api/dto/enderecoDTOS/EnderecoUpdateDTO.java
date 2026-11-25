package br.com.marea.api.dto.enderecoDTOS;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class EnderecoUpdateDTO {

    @Size(max = 50)
    private String apelido;

    @NotBlank
    @Size(max = 150)
    private String destinatario;

    @NotBlank
    @Pattern(regexp = "^\\d{8}$")
    private String cep;

    @NotBlank
    @Size(max = 150)
    private String logradouro;

    @NotBlank
    @Size(max = 20)
    private String numero;

    @Size(max = 100)
    private String complemento;

    @NotBlank
    @Size(max = 100)
    private String bairro;

    @NotBlank
    @Size(max = 100)
    private String cidade;

    @NotBlank
    @Pattern(regexp = "^[A-Za-z]{2}$")
    private String uf;

    @NotNull
    private Boolean principal;
}
