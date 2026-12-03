package br.com.marea.api.controller;

import br.com.marea.api.dto.PaginaResponseDTO;
import br.com.marea.api.dto.usuarioDTOS.UsuarioAlterarSenhaDTO;
import br.com.marea.api.dto.usuarioDTOS.UsuarioDetalhadoResponseDTO;
import br.com.marea.api.dto.usuarioDTOS.UsuarioRequestDTO;
import br.com.marea.api.dto.usuarioDTOS.UsuarioResponseDTO;
import br.com.marea.api.dto.usuarioDTOS.UsuarioUpdateDTO;
import br.com.marea.api.exception.handler.ErroResponseDTO;
import br.com.marea.api.security.RateLimitService;
import br.com.marea.api.service.UsuarioService;
import br.com.marea.api.util.enuns.TipoPerfil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
@RequestMapping("/api/usuarios")
@Tag(name = "Usuários", description = "Cadastro, consulta, atualização e desativação de usuários.")
@SecurityRequirement(name = "bearerAuth")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final RateLimitService rateLimitService;

    public UsuarioController(
            UsuarioService usuarioService,
            RateLimitService rateLimitService) {
        this.usuarioService = usuarioService;
        this.rateLimitService = rateLimitService;
    }

    // CADASTRO

    @PostMapping("/clientes")
    @SecurityRequirements
    @Operation(
            summary = "Cadastrar cliente",
            description = "Cria um novo usuário com perfil CLIENTE.")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Cliente cadastrado",
                    content = @Content(schema = @Schema(implementation = UsuarioResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dados inválidos",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "409",
                    description = "E-mail ou CPF já cadastrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public ResponseEntity<UsuarioResponseDTO> cadastrarCliente(
            @Valid @RequestBody UsuarioRequestDTO dto,
            HttpServletRequest request) {

        rateLimitService.verificarCadastro(request.getRemoteAddr());

        UsuarioResponseDTO criado = usuarioService.cadastrarCliente(dto);

        return ResponseEntity
                .created(ControllerSupport.location("/api/usuarios", criado.getId()))
                .body(criado);
    }

    @PostMapping("/admins")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Cadastrar administrador",
            description = "Cria um novo usuário com perfil ADMIN.")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "201",
                    description = "Administrador cadastrado",
                    content = @Content(schema = @Schema(implementation = UsuarioResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dados inválidos",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "409",
                    description = "E-mail ou CPF já cadastrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public ResponseEntity<UsuarioResponseDTO> cadastrarAdministrador(
            @Valid @RequestBody UsuarioRequestDTO dto) {

        UsuarioResponseDTO criado = usuarioService.cadastrarAdministrador(dto);

        return ResponseEntity
                .created(ControllerSupport.location("/api/usuarios", criado.getId()))
                .body(criado);
    }

    // BUSCAS

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Listar usuários",
            description = """
                    Lista usuários com filtros opcionais e combináveis.

                    Filtros disponíveis: nome, telefone, perfil, ativo e período
                    (criadoDe/criadoAte ou atualizadoDe/atualizadoAte).

                    Paginação: page (a partir de 0), size (1 a 100) e
                    sort (campo,asc|desc). Campos ordenáveis: id, nome, email,
                    criadoEm e atualizadoEm.
                    """)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Usuários encontrados",
                    content = @Content(schema = @Schema(
                            implementation = PaginaResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Filtro inválido, período incompleto ou paginação inválida",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public PaginaResponseDTO<UsuarioDetalhadoResponseDTO> listar(
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) String telefone,
            @RequestParam(required = false) TipoPerfil perfil,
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

        String nomeFiltro = ControllerSupport.textoOpcional(nome, "Nome");
        String telefoneFiltro = ControllerSupport.textoOpcional(telefone, "Telefone");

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
                page, size, sort, Paginacao.CAMPOS_USUARIO, "nome,asc");

        return PaginaResponseDTO.de(usuarioService.listarDetalhados(
                nomeFiltro,
                telefoneFiltro,
                perfil,
                ativo,
                criadoDe,
                criadoAte,
                atualizadoDe,
                atualizadoAte,
                pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @acessoService.ehProprietario(#id)")
    @Operation(summary = "Buscar usuário por ID")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Usuário encontrado",
                    content = @Content(schema = @Schema(
                            implementation = UsuarioDetalhadoResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Usuário não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public UsuarioDetalhadoResponseDTO buscar(@PathVariable Long id) {
        return usuarioService.buscarDetalhadoPorId(id);
    }

    // ATUALIZAÇÃO

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or @acessoService.ehProprietario(#id)")
    @Operation(
            summary = "Atualizar usuário",
            description = "Atualiza nome, e-mail e telefone do usuário.")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Usuário atualizado",
                    content = @Content(schema = @Schema(implementation = UsuarioResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dados inválidos",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Usuário não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "409",
                    description = "E-mail já cadastrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public UsuarioResponseDTO atualizar(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioUpdateDTO dto) {

        return usuarioService.atualizarUsuario(id, dto);
    }

    @PatchMapping("/{id}/senha")
    @PreAuthorize("@acessoService.ehProprietario(#id)")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            summary = "Alterar senha",
            description = "Altera a senha do usuário após validar a senha atual.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Senha alterada"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Senha atual incorreta ou dados inválidos",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Usuário não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public void alterarSenha(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioAlterarSenhaDTO dto) {

        rateLimitService.verificarTrocaSenha(id);

        usuarioService.alterarSenha(id, dto);

        rateLimitService.limparTrocaSenha(id);
    }

    @PatchMapping("/{id}/desativar")
    @PreAuthorize("hasRole('ADMIN') or @acessoService.ehProprietario(#id)")
    @Operation(
            summary = "Desativar usuário",
            description = "Marca o usuário como inativo (exclusão lógica).")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Usuário desativado",
                    content = @Content(schema = @Schema(implementation = UsuarioResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Usuário já está desativado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Usuário não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public UsuarioResponseDTO desativar(@PathVariable Long id) {
        return usuarioService.desativarUsuario(id);
    }

    @PatchMapping("/{id}/ativar")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Ativar usuário",
            description = "Reativa um usuário previamente desativado.")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Usuário ativado",
                    content = @Content(schema = @Schema(implementation = UsuarioResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Usuário já está ativo",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "404",
                    description = "Usuário não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public UsuarioResponseDTO ativar(@PathVariable Long id) {
        return usuarioService.ativarUsuario(id);
    }
}
