package br.com.marea.api.controller;

import br.com.marea.api.dto.usuarioDTOS.UsuarioAlterarSenhaDTO;
import br.com.marea.api.dto.usuarioDTOS.UsuarioDetalhadoResponseDTO;
import br.com.marea.api.dto.usuarioDTOS.UsuarioRequestDTO;
import br.com.marea.api.dto.usuarioDTOS.UsuarioResponseDTO;
import br.com.marea.api.dto.usuarioDTOS.UsuarioUpdateDTO;
import br.com.marea.api.exception.handler.ErroResponseDTO;
import br.com.marea.api.service.UsuarioService;
import br.com.marea.api.util.enuns.TipoPerfil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/usuarios")
@Tag(name = "Usuários", description = "Cadastro, consulta, atualização e desativação de usuários.")
@SecurityRequirement(name = "bearerAuth")
public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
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
            @Valid @RequestBody UsuarioRequestDTO dto) {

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
                    """)
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Usuários encontrados",
                    content = @Content(array = @ArraySchema(
                            schema = @Schema(implementation = UsuarioDetalhadoResponseDTO.class)))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Filtro inválido ou período incompleto",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public List<UsuarioDetalhadoResponseDTO> listar(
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
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant atualizadoAte) {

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

        List<UsuarioDetalhadoResponseDTO> base;

        if (porCriacao) {
            base = usuarioService.filtrarDetalhadosPorCriacao(criadoDe, criadoAte);
        } else if (porAtualizacao) {
            base = usuarioService.filtrarDetalhadosPorAtualizacao(atualizadoDe, atualizadoAte);
        } else if (perfil != null && ativo != null) {
            base = usuarioService.filtrarDetalhadosPorPerfilEAtivo(perfil, ativo);
        } else if (perfil != null) {
            base = usuarioService.filtrarDetalhadosPorPerfil(perfil);
        } else if (ativo != null) {
            base = usuarioService.filtrarDetalhadosPorAtivo(ativo);
        } else if (telefoneFiltro != null) {
            base = usuarioService.filtrarDetalhadosPorTelefone(telefoneFiltro);
        } else if (nomeFiltro != null) {
            base = usuarioService.filtrarDetalhadosPorNome(nomeFiltro);
        } else {
            base = usuarioService.listarTodosDetalhados();
        }

        String nomeBusca = nomeFiltro == null ? null : nomeFiltro.toLowerCase(Locale.ROOT);

        return base.stream()
                .filter(usuario -> nomeBusca == null
                        || usuario.getNome().toLowerCase(Locale.ROOT).contains(nomeBusca))
                .filter(usuario -> telefoneFiltro == null
                        || telefoneFiltro.equals(usuario.getTelefone()))
                .filter(usuario -> perfil == null || usuario.getTipoUsuario() == perfil)
                .filter(usuario -> ativo == null || usuario.isAtivo() == ativo)
                .filter(usuario -> !porCriacao
                        || ControllerSupport.dentroDoPeriodo(
                                usuario.getCriadoEm(), criadoDe, criadoAte))
                .filter(usuario -> !porAtualizacao
                        || ControllerSupport.dentroDoPeriodo(
                                usuario.getAtualizadoEm(), atualizadoDe, atualizadoAte))
                .toList();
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

        usuarioService.alterarSenha(id, dto);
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
}
