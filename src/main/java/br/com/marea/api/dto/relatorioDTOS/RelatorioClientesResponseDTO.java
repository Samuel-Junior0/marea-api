package br.com.marea.api.dto.relatorioDTOS;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;
import java.util.List;

@Getter
@AllArgsConstructor
public class RelatorioClientesResponseDTO {
    private Instant inicio;
    private Instant fim;
    private long novosCadastros;
    private long totalClientes;
    private long clientesAtivos;
    private long clientesInativos;
    private List<CadastroPorDiaDTO> porDia;
    private List<ClienteCadastradoDTO> clientes;
}
