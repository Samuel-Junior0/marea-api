package br.com.marea.api.controller;

import br.com.marea.api.dto.authDTOS.LoginRequestDTO;
import br.com.marea.api.dto.authDTOS.LoginResponseDTO;
import br.com.marea.api.dto.usuarioDTOS.UsuarioDetalhadoResponseDTO;
import br.com.marea.api.exception.handler.ErroResponseDTO;
import br.com.marea.api.security.UsuarioDetails;
import br.com.marea.api.service.AuthService;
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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticação", description = "Login e dados do usuário autenticado.")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(
            summary = "Realizar login",
            description = "Autentica por e-mail e senha e devolve um access token JWT.")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Login realizado",
                    content = @Content(schema = @Schema(implementation = LoginResponseDTO.class))),
            @ApiResponse(
                    responseCode = "400",
                    description = "Dados inválidos",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "401",
                    description = "E-mail ou senha inválidos",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class))),
            @ApiResponse(
                    responseCode = "429",
                    description = "Muitas tentativas de login",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public LoginResponseDTO login(
            @Valid @RequestBody LoginRequestDTO dto,
            HttpServletRequest request) {

        return authService.login(dto, request.getRemoteAddr());
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(
            summary = "Buscar usuário autenticado",
            description = "Retorna os dados do usuário dono do token enviado.")
    @ApiResponses({
            @ApiResponse(
                    responseCode = "200",
                    description = "Usuário autenticado",
                    content = @Content(schema = @Schema(
                            implementation = UsuarioDetalhadoResponseDTO.class))),
            @ApiResponse(
                    responseCode = "401",
                    description = "Não autenticado",
                    content = @Content(schema = @Schema(implementation = ErroResponseDTO.class)))
    })
    public UsuarioDetalhadoResponseDTO me(
            @AuthenticationPrincipal UsuarioDetails usuario) {

        return authService.usuarioAtual(usuario.getId());
    }
}
