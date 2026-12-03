package br.com.marea.api.dto.pedidoDTOS;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Dados de entrega congelados no momento da compra.
 */
@Getter
@AllArgsConstructor
public class EnderecoEntregaResponseDTO {
    private String destinatario;
    private String cep;
    private String logradouro;
    private String numero;
    private String complemento;
    private String bairro;
    private String cidade;
    private String uf;
}
