package br.com.marea.api.controller;

import br.com.marea.api.dto.relatorioDTOS.RelatorioClientesResponseDTO;
import br.com.marea.api.dto.relatorioDTOS.RelatorioLucrosResponseDTO;
import br.com.marea.api.dto.relatorioDTOS.RelatorioVendasResponseDTO;
import br.com.marea.api.exception.handler.ErroResponseDTO;
import br.com.marea.api.service.RelatorioService;
import br.com.marea.api.util.enuns.StatusPedido;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/relatorios")
@Tag(name = "Relatórios", description = "Relatórios administrativos de vendas, clientes e lucros.")
@SecurityRequirement(name = "bearerAuth")
public class RelatorioController {

    private final RelatorioService relatorioService;

    public RelatorioController(RelatorioService relatorioService) {
        this.relatorioService = relatorioService;
    }

    @GetMapping("/vendas")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Relatório de vendas",
            description = """
                    Consolida as vendas do período informado.

                    Por padrão entram apenas pedidos com status de venda
                    confirmada (`PAGO`, `EM_SEPARACAO`, `ENVIADO` e `ENTREGUE`).
                    Informe `status` para consultar um status específico,
                    inclusive `AGUARDANDO_PAGAMENTO` ou `CANCELADO`.

                    Retorna totais, ticket médio, resumo por status, evolução
                    diária e os 10 produtos/variações mais vendidos.
                    """)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Relatório gerado",
                    content = @Content(schema = @Schema(
                            implementation = RelatorioVendasResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Período ausente, inválido ou status desconhecido",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public RelatorioVendasResponseDTO vendas(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant inicio,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant fim,
            @RequestParam(required = false) StatusPedido status) {

        ControllerSupport.validarPeriodo(inicio, fim);

        return relatorioService.vendas(inicio, fim, status);
    }

    @GetMapping("/clientes")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Relatório de cadastros de clientes",
            description = """
                    Consolida os clientes cadastrados no período informado.

                    Retorna o total de novos cadastros, a situação atual da base
                    de clientes, a evolução diária e a lista dos novos clientes.
                    """)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Relatório gerado",
                    content = @Content(schema = @Schema(
                            implementation = RelatorioClientesResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Período ausente ou inválido",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public RelatorioClientesResponseDTO clientes(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant inicio,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant fim) {

        ControllerSupport.validarPeriodo(inicio, fim);

        return relatorioService.clientes(inicio, fim);
    }

    @GetMapping("/lucros")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Relatório de lucros",
            description = """
                    Calcula o lucro bruto do período com base no custo interno
                    (`precoCusto`) congelado em cada item no momento da compra.

                    Fórmula: `receita dos itens - custo dos itens - descontos`.
                    O frete é informativo e não entra no lucro, pois seu custo
                    não é modelado. A margem bruta é o lucro dividido pela
                    receita dos itens.

                    No detalhamento por produto, o lucro considera a receita e
                    o custo do item; os descontos são do pedido e aparecem nos
                    totais e no consolidado diário.

                    Usa os mesmos filtros e o mesmo conjunto padrão de status do
                    relatório de vendas.
                    """)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Relatório gerado",
                    content = @Content(schema = @Schema(
                            implementation = RelatorioLucrosResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Período ausente, inválido ou status desconhecido",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public RelatorioLucrosResponseDTO lucros(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant inicio,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant fim,
            @RequestParam(required = false) StatusPedido status) {

        ControllerSupport.validarPeriodo(inicio, fim);

        return relatorioService.lucros(inicio, fim, status);
    }
}
