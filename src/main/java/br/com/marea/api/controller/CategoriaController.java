package br.com.marea.api.controller;

import br.com.marea.api.dto.CategoriaDTOS.CategoriaDetalhadaResponseDTO;
import br.com.marea.api.dto.CategoriaDTOS.CategoriaRequestDTO;
import br.com.marea.api.dto.CategoriaDTOS.CategoriaResponseDTO;
import br.com.marea.api.dto.CategoriaDTOS.CategoriaUpdateDTO;
import br.com.marea.api.dto.PaginaResponseDTO;
import br.com.marea.api.exception.handler.ErroResponseDTO;
import br.com.marea.api.service.CategoriaService;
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
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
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
@RequestMapping("/api/categorias")
@Tag(name = "Categorias", description = "Cadastro e manutenção das categorias de produtos.")
public class CategoriaController {

    private final CategoriaService categoriaService;

    public CategoriaController(CategoriaService categoriaService) {
        this.categoriaService = categoriaService;
    }

    // CADASTRO

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Cadastrar categoria")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Categoria cadastrada",
                    content = @Content(schema = @Schema(implementation = CategoriaResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dados inválidos",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "409",
                    description = "Nome ou slug já cadastrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public ResponseEntity<CategoriaResponseDTO> cadastrar(
            @Valid @RequestBody CategoriaRequestDTO dto) {

        CategoriaResponseDTO criada = categoriaService.cadastrar(dto);

        return ResponseEntity
                .created(ControllerSupport.location("/api/categorias", criada.getId()))
                .body(criada);
    }

    // BUSCAS

    @GetMapping
    @Operation(
            summary = "Listar categorias",
            description = """
                    Lista categorias com filtros opcionais e combináveis.

                    Filtros disponíveis: nome, ativo e período
                    (criadoDe/criadoAte ou atualizadoDe/atualizadoAte).

                    Paginação: page (a partir de 0), size (1 a 100) e
                    sort (campo,asc|desc). Campos ordenáveis: id, nome,
                    criadoEm e atualizadoEm.
                    """)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Categorias encontradas",
                    content = @Content(schema = @Schema(
                            implementation = PaginaResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Filtro inválido, período incompleto ou paginação inválida",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public PaginaResponseDTO<CategoriaDetalhadaResponseDTO> listar(
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) Boolean ativo,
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

        String nomeFiltro = ControllerSupport.textoOpcional(nome, "Nome da categoria");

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
                page, size, sort, Paginacao.CAMPOS_CATEGORIA, "nome,asc");

        return PaginaResponseDTO.de(categoriaService.listarDetalhadas(
                !isAdmin(),
                nomeFiltro,
                ativo,
                criadoDe,
                criadoAte,
                atualizadoDe,
                atualizadoAte,
                pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar categoria por ID")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Categoria encontrada",
                    content = @Content(schema = @Schema(
                            implementation = CategoriaDetalhadaResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Categoria não encontrada",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public CategoriaDetalhadaResponseDTO buscar(@PathVariable Long id) {

        return isAdmin()
                ? categoriaService.buscarDetalhadaPorId(id)
                : categoriaService.buscarDetalhadaPublicaPorId(id);
    }

    @GetMapping("/slug/{slug}")
    @Operation(summary = "Buscar categoria por slug")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Categoria encontrada",
                    content = @Content(schema = @Schema(
                            implementation = CategoriaDetalhadaResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Categoria não encontrada",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public CategoriaDetalhadaResponseDTO buscarPorSlug(@PathVariable String slug) {

        return isAdmin()
                ? categoriaService.buscarDetalhadaPorSlug(slug)
                : categoriaService.buscarDetalhadaPublicaPorSlug(slug);
    }

    // ATUALIZAÇÃO

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Atualizar categoria")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Categoria atualizada",
                    content = @Content(schema = @Schema(implementation = CategoriaResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dados inválidos",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Categoria não encontrada",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "409",
                    description = "Nome ou slug já cadastrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public CategoriaResponseDTO atualizar(
            @PathVariable Long id,
            @Valid @RequestBody CategoriaUpdateDTO dto) {

        return categoriaService.atualizar(id, dto);
    }

    @PatchMapping("/{id}/ativar")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Ativar categoria")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Categoria ativada",
                    content = @Content(schema = @Schema(implementation = CategoriaResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Categoria já está ativa",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Categoria não encontrada",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public CategoriaResponseDTO ativar(@PathVariable Long id) {
        return categoriaService.ativar(id);
    }

    @PatchMapping("/{id}/desativar")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Desativar categoria")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Categoria desativada",
                    content = @Content(schema = @Schema(implementation = CategoriaResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Categoria já está desativada",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Categoria não encontrada",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public CategoriaResponseDTO desativar(@PathVariable Long id) {
        return categoriaService.desativar(id);
    }

    // EXCLUSÃO

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            summary = "Excluir categoria",
            description = "Exclui definitivamente uma categoria sem produtos vinculados.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Categoria excluída"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Categoria possui produtos vinculados",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Categoria não encontrada",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public void excluir(@PathVariable Long id) {
        categoriaService.excluir(id);
    }

    // MÉTODOS AUXILIARES

    private boolean isAdmin() {

        Authentication autenticacao =
                SecurityContextHolder.getContext().getAuthentication();

        return autenticacao != null
                && autenticacao.isAuthenticated()
                && autenticacao.getAuthorities().stream()
                        .anyMatch(autoridade ->
                                "ROLE_ADMIN".equals(autoridade.getAuthority()));
    }
}
