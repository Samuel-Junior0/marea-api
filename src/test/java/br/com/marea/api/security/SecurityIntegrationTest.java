package br.com.marea.api.security;

import br.com.marea.api.model.Categoria;
import br.com.marea.api.model.Endereco;
import br.com.marea.api.model.Pedido;
import br.com.marea.api.model.Produto;
import br.com.marea.api.model.Usuario;
import br.com.marea.api.repository.CategoriaRepository;
import br.com.marea.api.repository.EnderecoRepository;
import br.com.marea.api.repository.PedidoRepository;
import br.com.marea.api.repository.ProdutoRepository;
import br.com.marea.api.repository.UsuarioRepository;
import br.com.marea.api.util.enuns.StatusPedido;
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

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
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

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private EnderecoRepository enderecoRepository;

    @Autowired
    private PedidoRepository pedidoRepository;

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

    private Categoria criarCategoria(String nome, boolean ativo) {
        Categoria categoria = new Categoria();
        categoria.setNome(nome);
        categoria.setSlug("cat-" + UUID.randomUUID().toString().substring(0, 8));
        categoria.setAtivo(ativo);
        return categoriaRepository.saveAndFlush(categoria);
    }

    private Produto criarProduto(
            Categoria categoria,
            String nome,
            boolean ativo,
            boolean publicado) {

        Produto produto = new Produto();
        produto.setCategoria(categoria);
        produto.setNome(nome);
        produto.setSlug("produto-" + UUID.randomUUID().toString().substring(0, 8));
        produto.setDescricao("Produto de teste");
        produto.setImagemUrl("https://exemplo.com/produto.png");
        produto.setGuiaMedidas("Guia de medidas");
        produto.setPreco(new BigDecimal("100.00"));
        produto.setAtivo(ativo);
        produto.setPublicado(publicado);
        return produtoRepository.saveAndFlush(produto);
    }

    private Endereco criarEndereco(Usuario usuario) {
        Endereco endereco = new Endereco();
        endereco.setUsuario(usuario);
        endereco.setDestinatario(usuario.getNome());
        endereco.setCep("58000000");
        endereco.setLogradouro("Rua Principal");
        endereco.setNumero("100");
        endereco.setBairro("Centro");
        endereco.setCidade("João Pessoa");
        endereco.setUf("PB");
        endereco.setPrincipal(true);
        endereco.setAtivo(true);
        return enderecoRepository.saveAndFlush(endereco);
    }

    private Pedido criarPedido(Usuario usuario, Endereco endereco) {
        Pedido pedido = new Pedido();
        pedido.setUsuario(usuario);
        pedido.setEndereco(endereco);
        pedido.setStatus(StatusPedido.AGUARDANDO_PAGAMENTO);
        pedido.setSubtotal(new BigDecimal("100.00"));
        pedido.setFrete(new BigDecimal("10.00"));
        pedido.setTotal(new BigDecimal("110.00"));
        return pedidoRepository.saveAndFlush(pedido);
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
    void clienteNaoDeveDespublicarProduto() throws Exception {
        Usuario cliente = criarUsuario(
                email("cliente"), SENHA_PADRAO, TipoPerfil.CLIENTE, true);
        Categoria categoria = criarCategoria("Roupas", true);
        Produto produto = criarProduto(categoria, "Produto publicado", true, true);

        String token = login(cliente.getEmail(), SENHA_PADRAO);

        mockMvc.perform(patch("/api/produtos/" + produto.getId() + "/despublicar")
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

    @Test
    void authMeDeveRetornarUsuarioAutenticado() throws Exception {
        Usuario cliente = criarUsuario(
                email("me"), SENHA_PADRAO, TipoPerfil.CLIENTE, true);

        String token = login(cliente.getEmail(), SENHA_PADRAO);

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(cliente.getId().intValue()))
                .andExpect(jsonPath("$.email").value(cliente.getEmail()));
    }

    @Test
    void authMeSemTokenDeveRetornar401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void corsDevePermitirOrigemConfigurada() throws Exception {
        mockMvc.perform(get("/api/produtos")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173"))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
                        "http://localhost:5173"))
                .andExpect(header().doesNotExist(
                        HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS));
    }

    @Test
    void respostasSensiveisNaoDevemSerCacheaveis() throws Exception {
        Usuario cliente = criarUsuario(
                email("cache"), SENHA_PADRAO, TipoPerfil.CLIENTE, true);

        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "%s",
                                  "senha": "%s"
                                }
                                """.formatted(cliente.getEmail(), SENHA_PADRAO)))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        HttpHeaders.CACHE_CONTROL, containsString("no-store")))
                .andExpect(header().string(HttpHeaders.PRAGMA, "no-cache"))
                .andReturn();

        String token = JsonPath.read(
                login.getResponse().getContentAsString(), "$.token");

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(header().string(
                        HttpHeaders.CACHE_CONTROL, containsString("no-store")))
                .andExpect(header().string(HttpHeaders.PRAGMA, "no-cache"));
    }

    @Test
    void corsDeveNegarOrigemNaoConfigurada() throws Exception {
        mockMvc.perform(get("/api/produtos")
                        .header(HttpHeaders.ORIGIN, "http://malicioso.example"))
                .andExpect(status().isForbidden());
    }

    @Test
    void ativacaoDeUsuarioDeveExigirAdmin() throws Exception {
        Usuario alvo = criarUsuario(
                email("alvo-ativar"), SENHA_PADRAO, TipoPerfil.CLIENTE, false);
        Usuario cliente = criarUsuario(
                email("solicitante"), SENHA_PADRAO, TipoPerfil.CLIENTE, true);
        Usuario admin = criarUsuario(
                email("admin-ativar"), SENHA_PADRAO, TipoPerfil.ADMIN, true);

        String tokenCliente = login(cliente.getEmail(), SENHA_PADRAO);

        mockMvc.perform(patch("/api/usuarios/" + alvo.getId() + "/ativar")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenCliente)))
                .andExpect(status().isForbidden());

        String tokenAdmin = login(admin.getEmail(), SENHA_PADRAO);

        mockMvc.perform(patch("/api/usuarios/" + alvo.getId() + "/ativar")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenAdmin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(true));
    }

    @Test
    void ativacaoDeUsuarioJaAtivoDeveRetornar400() throws Exception {
        Usuario admin = criarUsuario(
                email("admin-ja-ativo"), SENHA_PADRAO, TipoPerfil.ADMIN, true);
        Usuario cliente = criarUsuario(
                email("cliente-ja-ativo"), SENHA_PADRAO, TipoPerfil.CLIENTE, true);

        String tokenAdmin = login(admin.getEmail(), SENHA_PADRAO);

        mockMvc.perform(patch("/api/usuarios/" + cliente.getId() + "/ativar")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenAdmin)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem")
                        .value("Este usuário já está ativo"));
    }

    @Test
    void ativacaoDeUsuarioInexistenteDeveRetornar404() throws Exception {
        Usuario admin = criarUsuario(
                email("admin-ativar-404"), SENHA_PADRAO, TipoPerfil.ADMIN, true);

        String tokenAdmin = login(admin.getEmail(), SENHA_PADRAO);

        mockMvc.perform(patch("/api/usuarios/999999/ativar")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenAdmin)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void clienteNaoDeveAcessarEnderecosDeOutroUsuario() throws Exception {
        Usuario dono = criarUsuario(
                email("dono-endereco"), SENHA_PADRAO, TipoPerfil.CLIENTE, true);
        Usuario outro = criarUsuario(
                email("outro-endereco"), SENHA_PADRAO, TipoPerfil.CLIENTE, true);

        criarEndereco(dono);

        String token = login(outro.getEmail(), SENHA_PADRAO);

        mockMvc.perform(get("/api/usuarios/" + dono.getId() + "/enderecos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void clienteNaoDeveAcessarPedidosDeOutroUsuario() throws Exception {
        Usuario dono = criarUsuario(
                email("dono-pedido"), SENHA_PADRAO, TipoPerfil.CLIENTE, true);
        Usuario outro = criarUsuario(
                email("outro-pedido"), SENHA_PADRAO, TipoPerfil.CLIENTE, true);

        String token = login(outro.getEmail(), SENHA_PADRAO);

        mockMvc.perform(get("/api/usuarios/" + dono.getId() + "/pedidos")
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void pedidoDeOutroUsuarioNaPropriaRotaDeveRetornar404() throws Exception {
        Usuario dono = criarUsuario(
                email("dono-do-pedido"), SENHA_PADRAO, TipoPerfil.CLIENTE, true);
        Usuario outro = criarUsuario(
                email("outro-do-pedido"), SENHA_PADRAO, TipoPerfil.CLIENTE, true);

        Endereco endereco = criarEndereco(dono);
        Pedido pedido = criarPedido(dono, endereco);

        String token = login(outro.getEmail(), SENHA_PADRAO);

        mockMvc.perform(get("/api/usuarios/" + outro.getId()
                        + "/pedidos/" + pedido.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensagem").value(
                        "Pedido não encontrado com o ID: " + pedido.getId()));
    }

    @Test
    void catalogoPublicoNaoDeveExporProdutosInativosOuRascunhos() throws Exception {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        String nome = "Vitrine " + sufixo;

        Categoria ativa = criarCategoria("Cat Ativa " + sufixo, true);
        Categoria inativa = criarCategoria("Cat Inativa " + sufixo, false);

        Produto ativo = criarProduto(ativa, nome, true, true);
        criarProduto(ativa, nome, false, true);
        criarProduto(ativa, nome, true, false);
        criarProduto(inativa, nome, true, true);

        mockMvc.perform(get("/api/produtos")
                        .param("nome", nome)
                        .param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id")
                        .value(ativo.getId().intValue()));
    }

    @Test
    void catalogoPublicoNaoDeveExporCategoriasInativas() throws Exception {
        String sufixo = UUID.randomUUID().toString().substring(0, 8);
        String filtro = "Vitrine " + sufixo;

        Categoria ativa = criarCategoria("Ativa " + filtro, true);
        Categoria inativa = criarCategoria("Inativa " + filtro, false);

        mockMvc.perform(get("/api/categorias")
                        .param("nome", filtro)
                        .param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].id")
                        .value(ativa.getId().intValue()));

        mockMvc.perform(get("/api/categorias/" + inativa.getId()))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/categorias/slug/" + inativa.getSlug()))
                .andExpect(status().isNotFound());

        Usuario admin = criarUsuario(
                email("admin-categoria"), SENHA_PADRAO, TipoPerfil.ADMIN, true);
        String token = login(admin.getEmail(), SENHA_PADRAO);

        mockMvc.perform(get("/api/categorias/" + inativa.getId())
                        .header(HttpHeaders.AUTHORIZATION, bearer(token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(inativa.getId().intValue()));
    }

    @Test
    void cuponsDevemSerAcessiveisSomentePorAdmin() throws Exception {
        Usuario cliente = criarUsuario(
                email("cliente-cupom"), SENHA_PADRAO, TipoPerfil.CLIENTE, true);
        Usuario admin = criarUsuario(
                email("admin-cupom"), SENHA_PADRAO, TipoPerfil.ADMIN, true);

        String tokenCliente = login(cliente.getEmail(), SENHA_PADRAO);

        mockMvc.perform(get("/api/cupons")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenCliente)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        String tokenAdmin = login(admin.getEmail(), SENHA_PADRAO);

        mockMvc.perform(get("/api/cupons")
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenAdmin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void relatoriosDevemSerAcessiveisSomentePorAdmin() throws Exception {
        Usuario cliente = criarUsuario(
                email("cliente-relatorio"), SENHA_PADRAO, TipoPerfil.CLIENTE, true);
        Usuario admin = criarUsuario(
                email("admin-relatorio"), SENHA_PADRAO, TipoPerfil.ADMIN, true);

        String inicio = Instant.now().minus(1, ChronoUnit.DAYS).toString();
        String fim = Instant.now().plus(1, ChronoUnit.DAYS).toString();

        String tokenCliente = login(cliente.getEmail(), SENHA_PADRAO);

        mockMvc.perform(get("/api/relatorios/vendas")
                        .param("inicio", inicio)
                        .param("fim", fim)
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenCliente)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        String tokenAdmin = login(admin.getEmail(), SENHA_PADRAO);

        mockMvc.perform(get("/api/relatorios/vendas")
                        .param("inicio", inicio)
                        .param("fim", fim)
                        .header(HttpHeaders.AUTHORIZATION, bearer(tokenAdmin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPedidos").value(0));
    }
}
