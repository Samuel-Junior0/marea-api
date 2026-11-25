package br.com.marea.api.dto.enderecoDTOS;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;

@Getter
@AllArgsConstructor
public class EnderecoDetalhadoResponseDTO {

    private Long id;
    private String apelido;
    private String destinatario;
    private String cep;
    private String logradouro;
    private String numero;
    private String complemento;
    private String bairro;
    private String cidade;
    private String uf;
    private boolean principal;
    private boolean ativo;
    private Instant criadoEm;
    private Instant atualizadoEm;
}
