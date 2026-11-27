package br.com.marea.api.controllerTests;

import br.com.marea.api.controller.AuthController;
import br.com.marea.api.dto.authDTOS.LoginRequestDTO;
import br.com.marea.api.dto.authDTOS.LoginResponseDTO;
import br.com.marea.api.dto.usuarioDTOS.UsuarioDetalhadoResponseDTO;
import br.com.marea.api.exception.CredenciaisInvalidasException;
import br.com.marea.api.service.AuthService;
import br.com.marea.api.util.enuns.TipoPerfil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    private static final String CORPO_LOGIN = """
            {
              "email": "ana@exemplo.com",
              "senha": "Senha123"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    private UsuarioDetalhadoResponseDTO usuario() {
        return new UsuarioDetalhadoResponseDTO(
                1L, "Ana Silva", "ana@exemplo.com", null, "11999999999",
                TipoPerfil.CLIENTE, true, Instant.now(), Instant.now());
    }

    @Test
    void deveRealizarLoginComSucesso() throws Exception {
        when(authService.login(any(LoginRequestDTO.class), anyString()))
                .thenReturn(new LoginResponseDTO(
                        "token-jwt", "Bearer",
                        Instant.now().plusSeconds(1800), usuario()));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO_LOGIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("token-jwt"))
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.usuario.email").value("ana@exemplo.com"));
    }

    @Test
    void deveRetornar401QuandoSenhaEstiverErrada() throws Exception {
        when(authService.login(any(LoginRequestDTO.class), anyString()))
                .thenThrow(new CredenciaisInvalidasException(
                        "E-mail ou senha inválidos"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CORPO_LOGIN))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.mensagem")
                        .value("E-mail ou senha inválidos"));
    }

    @Test
    void deveRetornar401QuandoUsuarioEstiverInativo() throws Exception {
        when(authService.login(any(LoginRequestDTO.class), anyString()))
                .thenThrow(new CredenciaisInvalidasException(
                        "E-mail ou senha inválidos"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "inativo@exemplo.com",
                                  "senha": "Senha123"
                                }
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.mensagem")
                        .value("E-mail ou senha inválidos"));
    }

    @Test
    void deveRecusarLoginComDadosInvalidos() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "invalido",
                                  "senha": ""
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.campos").isNotEmpty());
    }
}
