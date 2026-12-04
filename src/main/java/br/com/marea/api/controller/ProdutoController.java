package br.com.marea.api.controller;

import br.com.marea.api.dto.PaginaResponseDTO;
import br.com.marea.api.dto.produtoDTOS.ProdutoDetalhadoResponseDTO;
import br.com.marea.api.dto.produtoDTOS.ProdutoRequestDTO;
import br.com.marea.api.dto.produtoDTOS.ProdutoResponseDTO;
import br.com.marea.api.dto.produtoDTOS.ProdutoUpdateDTO;
import br.com.marea.api.exception.handler.ErroResponseDTO;
import br.com.marea.api.service.ProdutoService;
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

import java.math.BigDecimal;
import java.time.Instant;

@RestController
@RequestMapping("/api/produtos")
@Tag(name = "Produtos", description = "Catálogo de produtos e seus filtros de busca.")
public class ProdutoController {

    private final ProdutoService produtoService;

    public ProdutoController(ProdutoService produtoService) {
        this.produtoService = produtoService;
    }

    // CADASTRO

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Cadastrar produto")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Produto cadastrado",
                    content = @Content(schema = @Schema(implementation = ProdutoResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dados inválidos ou categoria inativa",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Categoria não encontrada",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "409",
                    description = "Slug já cadastrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public ResponseEntity<ProdutoResponseDTO> cadastrar(
            @Valid @RequestBody ProdutoRequestDTO dto) {

        ProdutoResponseDTO criado = produtoService.cadastrar(dto);

        return ResponseEntity
                .created(ControllerSupport.location("/api/produtos", criado.getId()))
                .body(criado);
    }

    // BUSCAS

    @GetMapping
    @Operation(
            summary = "Listar produtos",
            description = """
                    Lista produtos com filtros opcionais e combináveis.

                    Filtros disponíveis: nome, ativo, categoriaId, faixa de preço
                    (precoMin/precoMax, sempre em par) e período
                    (criadoDe/criadoAte ou atualizadoDe/atualizadoAte).

                    Paginação: page (a partir de 0), size (1 a 100) e
                    sort (campo,asc|desc). Campos ordenáveis: id, nome, preco,
                    criadoEm e atualizadoEm.
                    """)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Produtos encontrados",
                    content = @Content(schema = @Schema(
                            implementation = PaginaResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Filtro inválido, faixa de preço incompleta, período incompleto ou paginação inválida",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public PaginaResponseDTO<ProdutoDetalhadoResponseDTO> listar(
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) Boolean ativo,
            @RequestParam(required = false) Long categoriaId,
            @RequestParam(required = false) BigDecimal precoMin,
            @RequestParam(required = false) BigDecimal precoMax,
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

        String nomeFiltro = ControllerSupport.textoOpcional(nome, "Nome do produto");

        boolean porPreco = precoMin != null || precoMax != null;

        if (porPreco) {
            validarFaixaDePreco(precoMin, precoMax);
        }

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
                page, size, sort, Paginacao.CAMPOS_PRODUTO, "nome,asc");

        return PaginaResponseDTO.de(produtoService.listarDetalhados(
                !isAdmin(),
                nomeFiltro,
                ativo,
                categoriaId,
                precoMin,
                precoMax,
                criadoDe,
                criadoAte,
                atualizadoDe,
                atualizadoAte,
                pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar produto por ID")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Produto encontrado",
                    content = @Content(schema = @Schema(
                            implementation = ProdutoDetalhadoResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Produto não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public ProdutoDetalhadoResponseDTO buscar(@PathVariable Long id) {

        return isAdmin()
                ? produtoService.buscarDetalhadoPorId(id)
                : produtoService.buscarDetalhadoPublicoPorId(id);
    }

    @GetMapping("/slug/{slug}")
    @Operation(summary = "Buscar produto por slug")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Produto encontrado",
                    content = @Content(schema = @Schema(
                            implementation = ProdutoDetalhadoResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Produto não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public ProdutoDetalhadoResponseDTO buscarPorSlug(@PathVariable String slug) {

        return isAdmin()
                ? produtoService.buscarDetalhadoPorSlug(slug)
                : produtoService.buscarDetalhadoPublicoPorSlug(slug);
    }

    // ATUALIZAÇÃO

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Atualizar produto")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Produto atualizado",
                    content = @Content(schema = @Schema(implementation = ProdutoResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dados inválidos ou categoria inativa",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Produto ou categoria não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "409",
                    description = "Slug já cadastrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public ProdutoResponseDTO atualizar(
            @PathVariable Long id,
            @Valid @RequestBody ProdutoUpdateDTO dto) {

        return produtoService.atualizar(id, dto);
    }

    @PatchMapping("/{id}/ativar")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Ativar produto")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Produto ativado",
                    content = @Content(schema = @Schema(implementation = ProdutoResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Produto já está ativo",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Produto não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public ProdutoResponseDTO ativar(@PathVariable Long id) {
        return produtoService.ativar(id);
    }

    @PatchMapping("/{id}/desativar")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Desativar produto")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Produto desativado",
                    content = @Content(schema = @Schema(implementation = ProdutoResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Produto já está desativado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Produto não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public ProdutoResponseDTO desativar(@PathVariable Long id) {
        return produtoService.desativar(id);
    }

    @PatchMapping("/{id}/publicar")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Publicar produto",
            description = """
                    Publica o produto na vitrine. Exige descrição, imagem,
                    guia de medidas e ao menos uma variação ativa.
                    """)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Produto publicado",
                    content = @Content(schema = @Schema(implementation = ProdutoResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Cadastro incompleto ou produto já publicado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Produto não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public ProdutoResponseDTO publicar(@PathVariable Long id) {
        return produtoService.publicar(id);
    }

    @PatchMapping("/{id}/despublicar")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Despublicar produto",
            description = """
                    Remove o produto da vitrine sem desativá-lo. O cadastro,
                    o estoque e as variações são preservados.
                    """)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Produto despublicado",
                    content = @Content(schema = @Schema(implementation = ProdutoResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Produto já está despublicado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Produto não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public ProdutoResponseDTO despublicar(@PathVariable Long id) {
        return produtoService.despublicar(id);
    }

    // EXCLUSÃO

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            summary = "Excluir produto",
            description = "Exclui definitivamente um produto sem itens de pedido vinculados.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Produto excluído"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Produto vinculado a itens de pedido",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Produto não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public void excluir(@PathVariable Long id) {
        produtoService.excluir(id);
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

    private void validarFaixaDePreco(BigDecimal precoMinimo, BigDecimal precoMaximo) {

        if (precoMinimo == null || precoMaximo == null) {
            throw new IllegalArgumentException(
                    "Informe os dois preços do filtro (mínimo e máximo)");
        }

        if (precoMinimo.signum() < 0 || precoMaximo.signum() < 0) {
            throw new IllegalArgumentException("Os preços não podem ser negativos");
        }

        if (precoMinimo.compareTo(precoMaximo) > 0) {
            throw new IllegalArgumentException(
                    "O preço mínimo não pode ser maior que o preço máximo");
        }
    }
}
