package br.com.marea.api.service;

import br.com.marea.api.dto.authDTOS.LoginRequestDTO;
import br.com.marea.api.dto.authDTOS.LoginResponseDTO;
import br.com.marea.api.dto.usuarioDTOS.UsuarioDetalhadoResponseDTO;
import br.com.marea.api.exception.CredenciaisInvalidasException;
import br.com.marea.api.security.JwtService;
import br.com.marea.api.security.LoginAttemptService;
import br.com.marea.api.security.UsuarioDetails;
import br.com.marea.api.security.UsuarioDetailsService;
import br.com.marea.api.util.AuditLogger;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;

/**
 * Autenticação por e-mail/senha e emissão do access token.
 */
@Service
public class AuthService {

    private static final String MENSAGEM_CREDENCIAIS_INVALIDAS =
            "E-mail ou senha inválidos";

    private final UsuarioDetailsService usuarioDetailsService;
    private final UsuarioService usuarioService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LoginAttemptService loginAttemptService;
    private final String hashFicticio;

    public AuthService(
            UsuarioDetailsService usuarioDetailsService,
            UsuarioService usuarioService,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            LoginAttemptService loginAttemptService) {

        this.usuarioDetailsService = usuarioDetailsService;
        this.usuarioService = usuarioService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.loginAttemptService = loginAttemptService;

        // Hash válido usado quando o e-mail não existe, para equalizar o tempo
        // de resposta e dificultar a enumeração de usuários.
        this.hashFicticio = passwordEncoder.encode("hash-ficticio-de-tempo");
    }

    public LoginResponseDTO login(LoginRequestDTO dto, String ip) {
        String emailNormalizado = normalizarEmail(dto.getEmail());

        loginAttemptService.verificarBloqueio(emailNormalizado, ip);

        UsuarioDetails usuario;

        try {
            usuario = (UsuarioDetails) usuarioDetailsService
                    .loadUserByUsername(emailNormalizado);
        } catch (UsernameNotFoundException excecao) {
            passwordEncoder.matches(dto.getSenha(), hashFicticio);
            loginAttemptService.registrarFalha(emailNormalizado, ip);
            AuditLogger.loginFalhou(emailNormalizado, ip);
            throw new CredenciaisInvalidasException(MENSAGEM_CREDENCIAIS_INVALIDAS);
        }

        boolean senhaConfere = passwordEncoder.matches(
                dto.getSenha(), usuario.getPassword());

        if (!senhaConfere || !usuario.isEnabled()) {
            loginAttemptService.registrarFalha(emailNormalizado, ip);
            AuditLogger.loginFalhou(emailNormalizado, ip);
            throw new CredenciaisInvalidasException(MENSAGEM_CREDENCIAIS_INVALIDAS);
        }

        loginAttemptService.limpar(emailNormalizado, ip);
        AuditLogger.loginSucesso(emailNormalizado, ip);

        String token = jwtService.gerarToken(usuario);

        return new LoginResponseDTO(
                token,
                "Bearer",
                jwtService.expiracaoDoToken(),
                usuarioService.buscarDetalhadoPorId(usuario.getId()));
    }

    public UsuarioDetalhadoResponseDTO usuarioAtual(Long usuarioId) {
        return usuarioService.buscarDetalhadoPorId(usuarioId);
    }

    private String normalizarEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
