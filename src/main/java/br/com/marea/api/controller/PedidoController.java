package br.com.marea.api.controller;

import br.com.marea.api.dto.PaginaResponseDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoDetalhadoResponseDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoRastreioUpdateDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoRequestDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoResponseDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoStatusUpdateDTO;
import br.com.marea.api.exception.handler.ErroResponseDTO;
import br.com.marea.api.service.PedidoService;
import br.com.marea.api.util.enuns.StatusPedido;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api")
@Tag(name = "Pedidos", description = "Criação, consulta e atualização de status dos pedidos.")
@SecurityRequirement(name = "bearerAuth")
public class PedidoController {

    private final PedidoService pedidoService;

    public PedidoController(PedidoService pedidoService) {
        this.pedidoService = pedidoService;
    }

    // CADASTRO

    @PostMapping("/usuarios/{usuarioId}/pedidos")
    @PreAuthorize("hasRole('ADMIN') or @acessoService.ehProprietario(#usuarioId)")
    @Operation(
            summary = "Cadastrar pedido",
            description = """
                    Cria um pedido para o usuário informado, reservando o estoque
                    dos produtos e calculando subtotal, frete e total.

                    O cabeçalho opcional `Idempotency-Key` evita pedidos
                    duplicados em retentativas. Reutilizar a mesma chave devolve
                    o pedido já criado sem debitar o estoque novamente.
                    """)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Pedido criado",
                    content = @Content(schema = @Schema(implementation = PedidoResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Itens inválidos, estoque insuficiente ou usuário inativo",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Usuário, endereço ou produto não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "409",
                    description = "Requisições simultâneas com a mesma Idempotency-Key",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public ResponseEntity<PedidoResponseDTO> cadastrar(
            @PathVariable Long usuarioId,
            @RequestHeader(value = "Idempotency-Key", required = false)
            String idempotencyKey,
            @Valid @RequestBody PedidoRequestDTO dto) {

        PedidoResponseDTO criado = pedidoService.cadastrar(
                usuarioId, dto, idempotencyKey);

        return ResponseEntity
                .created(ControllerSupport.locationAtual(criado.getId()))
                .body(criado);
    }

    // BUSCAS DO USUÁRIO

    @GetMapping("/usuarios/{usuarioId}/pedidos")
    @PreAuthorize("hasRole('ADMIN') or @acessoService.ehProprietario(#usuarioId)")
    @Operation(
            summary = "Listar pedidos do usuário",
            description = """
                    Lista os pedidos do usuário, com filtro opcional por status.

                    Paginação: page (a partir de 0), size (1 a 100) e
                    sort (campo,asc|desc). Campos ordenáveis: id, status, total,
                    criadoEm e atualizadoEm.
                    """)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Pedidos encontrados",
                    content = @Content(schema = @Schema(
                            implementation = PaginaResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Status inválido ou paginação inválida",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Usuário não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public PaginaResponseDTO<PedidoDetalhadoResponseDTO> listarPorUsuario(
            @PathVariable Long usuarioId,
            @RequestParam(required = false) StatusPedido status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = Paginacao.TAMANHO_PADRAO) int size,
            @RequestParam(required = false) String sort) {

        Pageable pageable = Paginacao.criar(
                page, size, sort, Paginacao.CAMPOS_PEDIDO, "criadoEm,desc");

        return PaginaResponseDTO.de(
                pedidoService.listarDetalhadosPorUsuario(usuarioId, status, pageable));
    }

    @GetMapping("/usuarios/{usuarioId}/pedidos/{pedidoId}")
    @PreAuthorize("hasRole('ADMIN') or @acessoService.ehProprietario(#usuarioId)")
    @Operation(summary = "Buscar pedido do usuário por ID")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Pedido encontrado",
                    content = @Content(schema = @Schema(
                            implementation = PedidoDetalhadoResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Pedido não encontrado para o usuário informado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public PedidoDetalhadoResponseDTO buscarPorUsuario(
            @PathVariable Long usuarioId,
            @PathVariable Long pedidoId) {

        return pedidoService.buscarDetalhadoPorUsuarioEId(usuarioId, pedidoId);
    }

    // BUSCAS ADMINISTRATIVAS

    @GetMapping("/pedidos")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Listar todos os pedidos",
            description = """
                    Lista todos os pedidos com filtros opcionais e combináveis.

                    Filtros disponíveis: status e período
                    (criadoDe/criadoAte ou atualizadoDe/atualizadoAte).

                    Paginação: page (a partir de 0), size (1 a 100) e
                    sort (campo,asc|desc). Campos ordenáveis: id, status, total,
                    criadoEm e atualizadoEm.
                    """)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Pedidos encontrados",
                    content = @Content(schema = @Schema(
                            implementation = PaginaResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Status inválido, período incompleto ou paginação inválida",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public PaginaResponseDTO<PedidoDetalhadoResponseDTO> listar(
            @RequestParam(required = false) StatusPedido status,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant criadoDe,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant criadoAte,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant atualizadoDe,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant atualizadoAte,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = Paginacao.TAMANHO_PADRAO) int size,
            @RequestParam(required = false) String sort) {

        boolean porCriacao = ControllerSupport.periodoInformado(criadoDe, criadoAte);
        boolean porAtualizacao = ControllerSupport.periodoInformado(atualizadoDe, atualizadoAte);

        ControllerSupport.validarPeriodoUnico(porCriacao, porAtualizacao);

        if (porCriacao) {
            ControllerSupport.validarPeriodo(criadoDe, criadoAte);
        }
        if (porAtualizacao) {
            ControllerSupport.validarPeriodo(atualizadoDe, atualizadoAte);
        }

        Pageable pageable = Paginacao.criar(
                page, size, sort, Paginacao.CAMPOS_PEDIDO, "criadoEm,desc");

        return PaginaResponseDTO.de(pedidoService.listarDetalhados(
                status,
                criadoDe,
                criadoAte,
                atualizadoDe,
                atualizadoAte,
                pageable));
    }

    @GetMapping("/pedidos/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Buscar pedido por ID")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Pedido encontrado",
                    content = @Content(schema = @Schema(
                            implementation = PedidoDetalhadoResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Pedido não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public PedidoDetalhadoResponseDTO buscar(@PathVariable Long id) {
        return pedidoService.buscarDetalhadoPorId(id);
    }

    // ATUALIZAÇÃO

    @PatchMapping("/pedidos/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Alterar status do pedido",
            description = """
                    Altera o status respeitando as transições permitidas.
                    Ao cancelar, o estoque dos itens é restaurado.
                    """)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Status alterado",
                    content = @Content(schema = @Schema(implementation = PedidoResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Status inválido ou transição não permitida",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Pedido não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public PedidoResponseDTO alterarStatus(
            @PathVariable Long id,
            @Valid @RequestBody PedidoStatusUpdateDTO dto) {

        return pedidoService.alterarStatus(id, dto);
    }

    @PatchMapping("/pedidos/{id}/rastreio")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Registrar código de rastreio",
            description = """
                    Registra o código de rastreio do pedido e notifica o
                    cliente por e-mail quando a notificação está habilitada.
                    """)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Rastreio registrado",
                    content = @Content(schema = @Schema(
                            implementation = PedidoDetalhadoResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Código de rastreio inválido",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Pedido não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public PedidoDetalhadoResponseDTO alterarRastreio(
            @PathVariable Long id,
            @Valid @RequestBody PedidoRastreioUpdateDTO dto) {

        return pedidoService.alterarRastreio(id, dto);
    }

    // EXCLUSÃO

    @DeleteMapping("/pedidos/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            summary = "Excluir pedido",
            description = "Exclui definitivamente um pedido cancelado.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Pedido excluído"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Somente pedidos cancelados podem ser excluídos",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Pedido não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public void excluir(@PathVariable Long id) {
        pedidoService.excluir(id);
    }
}
