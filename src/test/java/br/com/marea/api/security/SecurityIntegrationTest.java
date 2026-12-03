package br.com.marea.api.security;

import br.com.marea.api.model.Usuario;
import br.com.marea.api.repository.UsuarioRepository;
import br.com.marea.api.util.enuns.TipoPerfil;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SecurityIntegrationTest {

    private static final String SENHA_PADRAO = "Senha12345";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JwtProperties jwtProperties;

    private String email(String prefixo) {
        return prefixo + UUID.randomUUID().toString().substring(0, 8)
                + "@teste.com";
    }

    private Usuario criarUsuario(
            String email,
            String senha,
            TipoPerfil perfil,
            boolean ativo) {

        Usuario usuario = new Usuario();
        usuario.setNome("Usuário de teste");
        usuario.setEmail(email);
        usuario.setSenhaHash(passwordEncoder.encode(senha));
        usuario.setTipoPerfil(perfil);
        usuario.setAtivo(ativo);

        return usuarioRepository.saveAndFlush(usuario);
    }

    private String login(String email, String senha) throws Exception {
        MvcResult resultado = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "senha": "%s"
                                }
                                """.formatted(email, senha)))
                .andExpect(status().isOk())
                .andReturn();

        return JsonPath.read(
                resultado.getResponse().getContentAsString(), "$.token");
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    @Test
    void catalogoDeveSerAcessivelSemToken() throws Exception {
        mockMvc.perform(get("/api/produtos"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/categorias"))
                .andExpect(status().isOk());
    }

    @Test
    void rotaProtegidaSemTokenDeveRetornar401() throws Exception {
        mockMvc.perform(get("/api/usuarios"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.caminho").value("/api/usuarios"));
    }

    @Test
    void tokenInvalidoDeveRetornar401() throws Exception {
        mockMvc.perform(get("/api/usuarios")
                        .header(HttpHeaders.AUTHORIZATION,
                                bearer("token-invalido")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void tokenExpiradoDeveRetornar401() throws Exception {
        Usuario usuario = criarUsuario(
                email("expirado"), SENHA_PADRAO, TipoPerfil.CLIENTE, true);

        JwtService geradorExpirado = new JwtService(
                jwtProperties,
                Clock.fixed(
                        Instant.now().minus(1, ChronoUnit.HOURS),
                        ZoneOffset.UTC));

        String token = geradorExpirado.gerarToken(new UsuarioDetails(usuario));

        mockMvc.perform(get("/api/usuarios/" + usuario.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void cadastroDeAdminDeveExigirAdmin() throws Exception {
        Usuario cliente = criarUsuario(
                email("semadmin"), SENHA_PADRAO, TipoPerfil.CLIENTE, true);
        Usuario admin = criarUsuario(
                email("comadmin"), SENHA_PADRAO, TipoPerfil.ADMIN, true);

        String emailNovoAdmin = email("novoadmin");
        String corpo = """
                {
                  "nome": "Novo Administrador",
                  "email": "%s",
                  "senha": "Senha12345"
                }
                """.formatted(emailNovoAdmin);

        String tokenCliente = login(cliente.getEmail(), SENHA_PADRAO);

        mockMvc.perform(post("/api/usuarios/admins")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenCliente))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isForbidden());

        String tokenAdmin = login(admin.getEmail(), SENHA_PADRAO);

        mockMvc.perform(post("/api/usuarios/admins")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipoPerfil").value("ADMIN"));
    }

    @Test
    void clienteNaoDeveAcessarRotaAdministrativa() throws Exception {
        Usuario cliente = criarUsuario(
                email("cliente"), SENHA_PADRAO, TipoPerfil.CLIENTE, true);

        String token = login(cliente.getEmail(), SENHA_PADRAO);

        mockMvc.perform(get("/api/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void clienteDeveAcessarProprioRecurso() throws Exception {
        Usuario cliente = criarUsuario(
                email("proprio"), SENHA_PADRAO, TipoPerfil.CLIENTE, true);

        String token = login(cliente.getEmail(), SENHA_PADRAO);

        mockMvc.perform(get("/api/usuarios/" + cliente.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(cliente.getId()));
    }

    @Test
    void clienteNaoDeveAcessarRecursoDeOutroUsuario() throws Exception {
        Usuario cliente = criarUsuario(
                email("dono"), SENHA_PADRAO, TipoPerfil.CLIENTE, true);
        Usuario outro = criarUsuario(
                email("outro"), SENHA_PADRAO, TipoPerfil.CLIENTE, true);

        String token = login(cliente.getEmail(), SENHA_PADRAO);

        mockMvc.perform(get("/api/usuarios/" + outro.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void adminDeveAcessarRecursoDeOutroUsuario() throws Exception {
        Usuario admin = criarUsuario(
                email("admin"), SENHA_PADRAO, TipoPerfil.ADMIN, true);
        Usuario cliente = criarUsuario(
                email("alvo"), SENHA_PADRAO, TipoPerfil.CLIENTE, true);

        String token = login(admin.getEmail(), SENHA_PADRAO);

        mockMvc.perform(get("/api/usuarios/" + cliente.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(cliente.getId()));

        mockMvc.perform(get("/api/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk());
    }

    @Test
    void usuarioInativoDeveReceber401() throws Exception {
        Usuario inativo = criarUsuario(
                email("inativo"), SENHA_PADRAO, TipoPerfil.CLIENTE, false);

        String token = jwtService.gerarToken(new UsuarioDetails(inativo));

        mockMvc.perform(get("/api/usuarios/" + inativo.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void trocaDeSenhaDeveInvalidarTokenAntigo() throws Exception {
        Usuario cliente = criarUsuario(
                email("senha"), "SenhaAntiga1", TipoPerfil.CLIENTE, true);

        String tokenAntigo = login(cliente.getEmail(), "SenhaAntiga1");

        mockMvc.perform(patch("/api/usuarios/" + cliente.getId() + "/senha")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenAntigo))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "senhaAtual": "SenhaAntiga1",
                                  "novaSenha": "SenhaNova123",
                                  "confirmarSenha": "SenhaNova123"
                                }
                                """))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/usuarios/" + cliente.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenAntigo)))
                .andExpect(status().isUnauthorized());

        String tokenNovo = login(cliente.getEmail(), "SenhaNova123");

        mockMvc.perform(get("/api/usuarios/" + cliente.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenNovo)))
                .andExpect(status().isOk());
    }

    @Test
    void desativacaoDeveInvalidarTokenAntigo() throws Exception {
        Usuario cliente = criarUsuario(
                email("desativar"), SENHA_PADRAO, TipoPerfil.CLIENTE, true);

        String token = login(cliente.getEmail(), SENHA_PADRAO);

        mockMvc.perform(patch("/api/usuarios/" + cliente.getId() + "/desativar")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/usuarios/" + cliente.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deveEmitirHstsNasRespostas() throws Exception {
        mockMvc.perform(get("/api/produtos")
                        .header("X-Forwarded-Proto", "https"))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        "Strict-Transport-Security",
                        containsString("max-age=31536000")))
                .andExpect(header().string(
                        "Strict-Transport-Security",
                        containsString("includeSubDomains")));
    }

    @Test
    void rateLimitDeveUsarIpEncaminhadoPeloProxy() throws Exception {
        Usuario cliente = criarUsuario(
                email("forwarded"), SENHA_PADRAO, TipoPerfil.CLIENTE, true);

        String ipOriginal = "203.0.113.10";
        String outroIp = "198.51.100.20";
        String corpoErrado = """
                {
                  "email": "%s",
                  "senha": "SenhaErrada1"
                }
                """.formatted(cliente.getEmail());

        for (int tentativa = 1; tentativa <= 5; tentativa++) {
            mockMvc.perform(post("/api/auth/login")
                            .header("X-Forwarded-For", ipOriginal)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(corpoErrado))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/auth/login")
                        .header("X-Forwarded-For", ipOriginal)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoErrado))
                .andExpect(status().isTooManyRequests());

        mockMvc.perform(post("/api/auth/login")
                        .header("X-Forwarded-For", outroIp)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoErrado))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void sextaTentativaDeLoginDeveRetornar429() throws Exception {
        Usuario cliente = criarUsuario(
                email("rate"), SENHA_PADRAO, TipoPerfil.CLIENTE, true);

        for (int tentativa = 1; tentativa <= 5; tentativa++) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "email": "%s",
                                      "senha": "SenhaErrada1"
                                    }
                                    """.formatted(cliente.getEmail())))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "senha": "SenhaErrada1"
                                }
                                """.formatted(cliente.getEmail())))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429));
    }
}
