package br.com.marea.api.exception.handler;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;
import java.util.List;

/**
 * Corpo padrão de resposta para erros da API.
 */
@Getter
@AllArgsConstructor
public class ErroResponseDTO {

    private Instant timestamp;
    private int status;
    private String erro;
    private String mensagem;
    private String caminho;
    private List<CampoErro> campos;

    /**
     * Detalhe de um campo inválido em uma requisição.
     */
    public record CampoErro(String campo, String mensagem) {
    }
}
