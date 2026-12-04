package br.com.marea.api.controller;

import br.com.marea.api.dto.PaginaResponseDTO;
import br.com.marea.api.dto.cupomDTOS.CupomRequestDTO;
import br.com.marea.api.dto.cupomDTOS.CupomResponseDTO;
import br.com.marea.api.exception.handler.ErroResponseDTO;
import br.com.marea.api.service.CupomService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/cupons")
@Tag(name = "Cupons", description = "Cadastro e manutenção de cupons de desconto.")
@SecurityRequirement(name = "bearerAuth")
public class CupomController {

    private final CupomService cupomService;

    public CupomController(CupomService cupomService) {
        this.cupomService = cupomService;
    }

    // CADASTRO

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Cadastrar cupom",
            description = """
                    Cadastra um cupom com vigência limitada. O desconto pode ser
                    percentual (até 100%) ou um valor fixo em reais.

                    `quantidadeMaxima` é opcional: quando omitido, o cupom tem usos
                    ilimitados até o fim da vigência.
                    """)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Cupom cadastrado",
                    content = @Content(schema = @Schema(implementation = CupomResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dados inválidos ou fim da vigência no passado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "409",
                    description = "Código de cupom já cadastrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public ResponseEntity<CupomResponseDTO> cadastrar(
            @Valid @RequestBody CupomRequestDTO dto) {

        CupomResponseDTO criado = cupomService.cadastrar(dto);

        return ResponseEntity
                .created(ControllerSupport.location("/api/cupons", criado.getId()))
                .body(criado);
    }

    // BUSCAS

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Listar cupons",
            description = """
                    Lista cupons com filtros opcionais e combináveis.

                    Filtros disponíveis: codigo, ativo, vigente e período de
                    criação (criadoDe/criadoAte).

                    Paginação: page (a partir de 0), size (1 a 100) e
                    sort (campo,asc|desc). Campos ordenáveis: id, codigo, fimEm,
                    quantidadeUsada, criadoEm e atualizadoEm.
                    """)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Cupons encontrados",
                    content = @Content(schema = @Schema(
                            implementation = PaginaResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Filtro inválido, período incompleto ou paginação inválida",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public PaginaResponseDTO<CupomResponseDTO> listar(
            @RequestParam(required = false) String codigo,
            @RequestParam(required = false) Boolean ativo,
            @RequestParam(required = false) Boolean vigente,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant criadoDe,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant criadoAte,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = Paginacao.TAMANHO_PADRAO) int size,
            @RequestParam(required = false) String sort) {

        String codigoFiltro = ControllerSupport.textoOpcional(codigo, "Código do cupom");

        boolean porCriacao = ControllerSupport.periodoInformado(criadoDe, criadoAte);

        if (porCriacao) {
            ControllerSupport.validarPeriodo(criadoDe, criadoAte);
        }

        Pageable pageable = Paginacao.criar(
                page, size, sort, Paginacao.CAMPOS_CUPOM, "criadoEm,desc");

        return PaginaResponseDTO.de(cupomService.listar(
                codigoFiltro, ativo, vigente, criadoDe, criadoAte, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Buscar cupom por ID")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Cupom encontrado",
                    content = @Content(schema = @Schema(implementation = CupomResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Cupom não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public CupomResponseDTO buscar(@PathVariable Long id) {
        return cupomService.buscarPorId(id);
    }

    // ATUALIZAÇÃO

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Atualizar cupom")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Cupom atualizado",
                    content = @Content(schema = @Schema(implementation = CupomResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dados inválidos",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Cupom não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "409",
                    description = "Código de cupom já cadastrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public CupomResponseDTO atualizar(
            @PathVariable Long id,
            @Valid @RequestBody CupomRequestDTO dto) {

        return cupomService.atualizar(id, dto);
    }

    @PatchMapping("/{id}/ativar")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Ativar cupom")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Cupom ativado",
                    content = @Content(schema = @Schema(implementation = CupomResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Cupom já está ativo",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Cupom não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public CupomResponseDTO ativar(@PathVariable Long id) {
        return cupomService.ativar(id);
    }

    @PatchMapping("/{id}/desativar")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Desativar cupom")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Cupom desativado",
                    content = @Content(schema = @Schema(implementation = CupomResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Cupom já está desativado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Cupom não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public CupomResponseDTO desativar(@PathVariable Long id) {
        return cupomService.desativar(id);
    }

    // EXCLUSÃO

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            summary = "Excluir cupom",
            description = "Exclui definitivamente um cupom que ainda não foi utilizado.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Cupom excluído"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Cupom já utilizado em pedidos",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Cupom não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public void excluir(@PathVariable Long id) {
        cupomService.excluir(id);
    }
}
