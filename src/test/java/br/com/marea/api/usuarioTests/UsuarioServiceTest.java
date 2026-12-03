
package br.com.marea.api.usuarioTests;

import br.com.marea.api.ApiApplication;
import br.com.marea.api.dto.usuarioDTOS.UsuarioAlterarSenhaDTO;
import br.com.marea.api.dto.usuarioDTOS.UsuarioRequestDTO;
import br.com.marea.api.dto.usuarioDTOS.UsuarioResponseDTO;
import br.com.marea.api.dto.usuarioDTOS.UsuarioUpdateDTO;
import br.com.marea.api.model.Usuario;
import br.com.marea.api.repository.UsuarioRepository;
import br.com.marea.api.service.UsuarioService;
import br.com.marea.api.util.enuns.TipoPerfil;

import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

public class UsuarioServiceTest {

    private static UsuarioService usuarioService;
    private static UsuarioRepository usuarioRepository;
    private static PasswordEncoder passwordEncoder;

    private static int testesRealizados = 0;

    public static void main(String[] args) {

        SpringApplication app = new SpringApplication(ApiApplication.class);

        app.setDefaultProperties(Map.of(
                "spring.devtools.restart.enabled", "false"
        ));

        try (ConfigurableApplicationContext context = app.run(args)) {

            usuarioService = context.getBean(UsuarioService.class);
            usuarioRepository = context.getBean(UsuarioRepository.class);
            passwordEncoder = context.getBean(PasswordEncoder.class);

            executarTestes();

            System.out.println("\n==================================");
            System.out.println("TOTAL DE TESTES: " + testesRealizados);
            System.out.println("TODOS OS TESTES FORAM EXECUTADOS!");
            System.out.println("==================================");
        }
    }

    private static void executarTestes() {

        System.out.println("\n===== TESTES DO USUARIO SERVICE =====\n");

        String identificador = UUID.randomUUID()
                .toString().substring(0, 8);

        String emailCliente = "cliente" + identificador + "@teste.com";
        String emailAdmin = "admin" + identificador + "@teste.com";

        String cpfCliente = gerarCpf();
        String cpfAdmin = gerarCpf();

        // ==========================================
        // 1. CADASTROS
        // ==========================================

        UsuarioRequestDTO clienteDTO = novoUsuario(
                "Cliente Teste",
                emailCliente,
                "Senha123",
                cpfCliente,
                "11999999999"
        );

        var cliente = usuarioService.cadastrarCliente(clienteDTO);

        verificar(cliente != null, "Cadastrar cliente");
        verificar(cliente.getId() != null, "Gerar ID do cliente");
        verificar(cliente.isAtivo(), "Cliente começa ativo");

        verificar(
                usuarioRepository.findById(cliente.getId())
                        .orElseThrow()
                        .getTipoPerfil() == TipoPerfil.CLIENTE,
                "Cadastrar cliente com perfil correto"
        );

        UsuarioRequestDTO adminDTO = novoUsuario(
                "Administrador Teste",
                emailAdmin,
                "Senha123",
                cpfAdmin,
                "11888888888"
        );

        var admin = usuarioService.cadastrarAdministrador(adminDTO);

        verificar(admin != null, "Cadastrar administrador");

        verificar(
                usuarioRepository.findById(admin.getId())
                        .orElseThrow()
                        .getTipoPerfil() == TipoPerfil.ADMIN,
                "Cadastrar administrador com perfil correto"
        );

        // ==========================================
        // 2. VALIDAÇÕES DE CADASTRO
        // ==========================================

        verificarFalha(
                () -> usuarioService.cadastrarCliente(null),
                "Impedir cadastro com DTO nulo"
        );

        verificarFalha(
                () -> usuarioService.cadastrarCliente(
                        novoUsuario("", emailCliente + "x", "Senha123",
                                gerarCpf(), "11777777777")),
                "Impedir cadastro com nome vazio"
        );

        verificarFalha(
                () -> usuarioService.cadastrarCliente(
                        novoUsuario("   ", emailCliente + "y", "Senha123",
                                gerarCpf(), "11777777776")),
                "Impedir cadastro com nome contendo apenas espaços"
        );

        verificarFalha(
                () -> usuarioService.cadastrarCliente(
                        novoUsuario("Cliente Teste", "", "Senha123",
                                gerarCpf(), "11777777775")),
                "Impedir cadastro com e-mail vazio"
        );

        verificarFalha(
                () -> usuarioService.cadastrarCliente(
                        novoUsuario("Cliente Teste", "   ", "Senha123",
                                gerarCpf(), "11777777774")),
                "Impedir cadastro com e-mail contendo apenas espaços"
        );

        verificarFalha(
                () -> usuarioService.cadastrarCliente(
                        novoUsuario("Cliente Teste", emailCliente + "z", "",
                                gerarCpf(), "11777777773")),
                "Impedir cadastro com senha vazia"
        );

        verificarFalha(
                () -> usuarioService.cadastrarCliente(
                        novoUsuario("Cliente Teste", emailCliente + "s1",
                                "SenhaSemNumero", gerarCpf(), "11777777772")),
                "Impedir cadastro com senha sem número"
        );

        verificarFalha(
                () -> usuarioService.cadastrarCliente(
                        novoUsuario("Cliente Teste", emailCliente + "s2",
                                "12345678", gerarCpf(), "11777777771")),
                "Impedir cadastro com senha sem letra"
        );

        verificarFalha(
                () -> usuarioService.cadastrarCliente(
                        novoUsuario("Cliente Teste", emailCliente + "s3",
                                "Ab1", gerarCpf(), "11777777770")),
                "Impedir cadastro com senha curta"
        );

        var clienteSemDocumento = usuarioService.cadastrarCliente(
                novoUsuario("Cliente Sem Documento", emailCliente + "w",
                        "Senha123", null, null)
        );

        verificar(
                clienteSemDocumento != null,
                "Cadastrar cliente sem CPF e telefone (campos opcionais)"
        );

        verificarFalha(
                () -> usuarioService.cadastrarCliente(
                        novoUsuario("Cliente Teste", emailCliente,
                                "OutraSenha123", gerarCpf(), "11666666666")),
                "Impedir cadastro com e-mail duplicado"
        );

        verificarFalha(
                () -> usuarioService.cadastrarCliente(
                        novoUsuario("Outro Cliente", emailCliente + "cpf",
                                "Senha123", cpfCliente, "11666666665")),
                "Impedir cadastro com CPF duplicado"
        );

        // ==========================================
        // 3. BUSCA POR E-MAIL
        // ==========================================

        UsuarioResponseDTO usuarioEncontrado =
                usuarioService.buscarPorEmail(emailCliente);

        verificar(usuarioEncontrado != null, "Buscar usuário por e-mail");

        verificar(
                usuarioEncontrado.getEmail().equals(emailCliente),
                "Conferir e-mail encontrado"
        );

        verificarFalha(
                () -> usuarioService.buscarPorEmail(null),
                "Impedir busca com e-mail nulo"
        );

        verificarFalha(
                () -> usuarioService.buscarPorEmail(""),
                "Impedir busca com e-mail vazio"
        );

        verificarFalha(
                () -> usuarioService.buscarPorEmail("   "),
                "Impedir busca com e-mail contendo apenas espaços"
        );

        verificarFalha(
                () -> usuarioService.buscarPorEmail(
                        "naoexiste" + identificador + "@teste.com"),
                "Impedir busca por e-mail inexistente"
        );

        // ==========================================
        // 4. FILTROS
        // ==========================================

        verificar(
                !usuarioService.filtrarPorNome("Cliente Teste").isEmpty(),
                "Filtrar usuários por nome"
        );

        verificar(
                !usuarioService.filtrarPorTelefone("11999999999").isEmpty(),
                "Filtrar usuários por telefone"
        );

        verificar(
                !usuarioService.filtrarPorPerfil(TipoPerfil.CLIENTE).isEmpty(),
                "Filtrar usuários por perfil"
        );

        verificar(
                !usuarioService.filtrarPorAtivo(true).isEmpty(),
                "Filtrar usuários ativos"
        );

        verificar(
                !usuarioService.filtrarPorPerfilEAtivo(
                        TipoPerfil.CLIENTE, true).isEmpty(),
                "Filtrar por perfil e situação"
        );

        verificarFalha(
                () -> usuarioService.filtrarPorNome(null),
                "Impedir filtro por nome nulo"
        );

        verificarFalha(
                () -> usuarioService.filtrarPorNome(""),
                "Impedir filtro por nome vazio"
        );

        verificarFalha(
                () -> usuarioService.filtrarPorNome("   "),
                "Impedir filtro por nome contendo apenas espaços"
        );

        verificarFalha(
                () -> usuarioService.filtrarPorTelefone(null),
                "Impedir filtro por telefone nulo"
        );

        verificarFalha(
                () -> usuarioService.filtrarPorTelefone(""),
                "Impedir filtro por telefone vazio"
        );

        verificarFalha(
                () -> usuarioService.filtrarPorPerfil(null),
                "Impedir filtro com perfil nulo"
        );

        // ==========================================
        // 5. BUSCAS DETALHADAS
        // ==========================================

        verificar(
                usuarioService.buscarDetalhadoPorId(cliente.getId()) != null,
                "Buscar usuário detalhado por ID"
        );

        verificar(
                usuarioService.buscarDetalhadoPorEmail(emailCliente) != null,
                "Buscar usuário detalhado por e-mail"
        );

        verificar(
                !usuarioService.listarTodosDetalhados().isEmpty(),
                "Listar usuários detalhados"
        );

        verificar(
                !usuarioService.filtrarDetalhadosPorNome("Cliente Teste").isEmpty(),
                "Filtrar detalhados por nome"
        );

        verificar(
                !usuarioService.filtrarDetalhadosPorTelefone("11999999999").isEmpty(),
                "Filtrar detalhados por telefone"
        );

        verificar(
                !usuarioService.filtrarDetalhadosPorPerfil(TipoPerfil.CLIENTE).isEmpty(),
                "Filtrar detalhados por perfil"
        );

        verificar(
                !usuarioService.filtrarDetalhadosPorAtivo(true).isEmpty(),
                "Filtrar detalhados por situação"
        );

        verificar(
                !usuarioService.filtrarDetalhadosPorPerfilEAtivo(
                        TipoPerfil.CLIENTE, true).isEmpty(),
                "Filtrar detalhados por perfil e situação"
        );

        Instant inicio = Instant.parse("2000-01-01T00:00:00Z");
        Instant fim = Instant.parse("2100-01-01T00:00:00Z");

        verificar(
                !usuarioService.filtrarDetalhadosPorCriacao(inicio, fim).isEmpty(),
                "Filtrar detalhados por período de criação"
        );

        verificar(
                !usuarioService.filtrarDetalhadosPorAtualizacao(inicio, fim).isEmpty(),
                "Filtrar detalhados por período de atualização"
        );

        verificarFalha(
                () -> usuarioService.filtrarDetalhadosPorCriacao(fim, inicio),
                "Impedir período de criação invertido"
        );

        verificarFalha(
                () -> usuarioService.filtrarDetalhadosPorAtualizacao(fim, inicio),
                "Impedir período de atualização invertido"
        );

        verificarFalha(
                () -> usuarioService.filtrarDetalhadosPorCriacao(null, fim),
                "Impedir período de criação com início nulo"
        );

        verificarFalha(
                () -> usuarioService.filtrarDetalhadosPorAtualizacao(inicio, null),
                "Impedir período de atualização com fim nulo"
        );

        // ==========================================
        // 6. ATUALIZAÇÃO
        // ==========================================

        UsuarioUpdateDTO updateDTO = new UsuarioUpdateDTO();
        updateDTO.setNome("Cliente Atualizado");
        updateDTO.setEmail(emailCliente);
        updateDTO.setTelefone("11333333333");

        var atualizado = usuarioService.atualizarUsuario(
                cliente.getId(), updateDTO
        );

        verificar(
                atualizado.getNome().equals("Cliente Atualizado"),
                "Atualizar nome do usuário"
        );

        verificar(
                usuarioRepository.findById(cliente.getId())
                        .orElseThrow()
                        .getTelefone().equals("11333333333"),
                "Atualizar telefone do usuário"
        );

        verificarFalha(
                () -> usuarioService.atualizarUsuario(cliente.getId(), null),
                "Impedir atualização com DTO nulo"
        );

        UsuarioUpdateDTO updateNomeVazio = new UsuarioUpdateDTO();
        updateNomeVazio.setNome("");
        updateNomeVazio.setEmail(emailCliente);
        updateNomeVazio.setTelefone("11333333333");

        verificarFalha(
                () -> usuarioService.atualizarUsuario(
                        cliente.getId(), updateNomeVazio),
                "Impedir atualização com nome vazio"
        );

        UsuarioUpdateDTO updateNomeEspacos = new UsuarioUpdateDTO();
        updateNomeEspacos.setNome("   ");
        updateNomeEspacos.setEmail(emailCliente);
        updateNomeEspacos.setTelefone("11333333333");

        verificarFalha(
                () -> usuarioService.atualizarUsuario(
                        cliente.getId(), updateNomeEspacos),
                "Impedir atualização com nome contendo apenas espaços"
        );

        UsuarioUpdateDTO updateEmailVazio = new UsuarioUpdateDTO();
        updateEmailVazio.setNome("Cliente Atualizado");
        updateEmailVazio.setEmail("");
        updateEmailVazio.setTelefone("11333333333");

        verificarFalha(
                () -> usuarioService.atualizarUsuario(
                        cliente.getId(), updateEmailVazio),
                "Impedir atualização com e-mail vazio"
        );

        UsuarioUpdateDTO updateEmailDuplicado = new UsuarioUpdateDTO();
        updateEmailDuplicado.setNome("Cliente Atualizado");
        updateEmailDuplicado.setEmail(emailAdmin);
        updateEmailDuplicado.setTelefone("11333333333");

        verificarFalha(
                () -> usuarioService.atualizarUsuario(
                        cliente.getId(), updateEmailDuplicado),
                "Impedir atualização com e-mail de outro usuário"
        );

        // ==========================================
        // 7. ALTERAÇÃO DE SENHA
        // ==========================================

        UsuarioAlterarSenhaDTO senhaDTO = new UsuarioAlterarSenhaDTO();
        senhaDTO.setSenhaAtual("Senha123");
        senhaDTO.setNovaSenha("NovaSenha123");
        senhaDTO.setConfirmarSenha("NovaSenha123");

        usuarioService.alterarSenha(cliente.getId(), senhaDTO);

        Usuario usuarioComNovaSenha = usuarioRepository
                .findById(cliente.getId())
                .orElseThrow();

        verificar(
                passwordEncoder.matches(
                        "NovaSenha123",
                        usuarioComNovaSenha.getSenhaHash()
                ),
                "Alterar senha com sucesso"
        );

        verificarFalha(
                () -> usuarioService.alterarSenha(cliente.getId(), null),
                "Impedir alteração de senha com DTO nulo"
        );

        UsuarioAlterarSenhaDTO senhaAtualIncorreta =
                new UsuarioAlterarSenhaDTO();

        senhaAtualIncorreta.setSenhaAtual("SenhaErrada123");
        senhaAtualIncorreta.setNovaSenha("OutraSenha123");
        senhaAtualIncorreta.setConfirmarSenha("OutraSenha123");

        verificarFalha(
                () -> usuarioService.alterarSenha(
                        cliente.getId(), senhaAtualIncorreta),
                "Impedir alteração com senha atual incorreta"
        );

        UsuarioAlterarSenhaDTO confirmacaoIncorreta =
                new UsuarioAlterarSenhaDTO();

        confirmacaoIncorreta.setSenhaAtual("NovaSenha123");
        confirmacaoIncorreta.setNovaSenha("OutraSenha123");
        confirmacaoIncorreta.setConfirmarSenha("SenhaDiferente123");

        verificarFalha(
                () -> usuarioService.alterarSenha(
                        cliente.getId(), confirmacaoIncorreta),
                "Impedir alteração com confirmação diferente"
        );

        UsuarioAlterarSenhaDTO senhaAtualVazia =
                new UsuarioAlterarSenhaDTO();

        senhaAtualVazia.setSenhaAtual("");
        senhaAtualVazia.setNovaSenha("OutraSenha123");
        senhaAtualVazia.setConfirmarSenha("OutraSenha123");

        verificarFalha(
                () -> usuarioService.alterarSenha(
                        cliente.getId(), senhaAtualVazia),
                "Impedir alteração com senha atual vazia"
        );

        // ==========================================
        // 8. DESATIVAÇÃO
        // ==========================================

        var desativado = usuarioService.desativarUsuario(cliente.getId());

        verificar(!desativado.isAtivo(), "Desativar usuário");

        Usuario usuarioDesativado = usuarioRepository
                .findById(cliente.getId())
                .orElseThrow();

        verificar(
                !usuarioDesativado.isAtivo(),
                "Persistir desativação no banco"
        );

        verificarFalha(
                () -> usuarioService.desativarUsuario(cliente.getId()),
                "Impedir desativação de usuário já desativado"
        );

        verificarFalha(
                () -> usuarioService.desativarUsuario(null),
                "Impedir desativação com ID nulo"
        );

        verificarFalha(
                () -> usuarioService.desativarUsuario(0L),
                "Impedir desativação com ID zero"
        );

        verificarFalha(
                () -> usuarioService.desativarUsuario(-1L),
                "Impedir desativação com ID negativo"
        );

        verificar(
                usuarioService.filtrarPorAtivo(false).stream()
                        .anyMatch(u -> u.getId().equals(cliente.getId())),
                "Encontrar usuário desativado no filtro de inativos"
        );

        System.out.println("\n===== TESTES FINALIZADOS =====");
    }

    private static UsuarioRequestDTO novoUsuario(
            String nome,
            String email,
            String senha,
            String cpf,
            String telefone) {

        UsuarioRequestDTO dto = new UsuarioRequestDTO();

        dto.setNome(nome);
        dto.setEmail(email);
        dto.setSenha(senha);
        dto.setCpf(cpf);
        dto.setTelefone(telefone);

        return dto;
    }

    private static String gerarCpf() {

        long numero = ThreadLocalRandom.current()
                .nextLong(100_000_000_000L);

        return String.format("%011d", numero);
    }

    private static void verificar(
            boolean condicao,
            String descricao) {

        if (!condicao) {
            throw new AssertionError("FALHOU: " + descricao);
        }

        testesRealizados++;
        System.out.println("PASSOU: " + descricao);
    }

    private static void verificarFalha(
            Runnable operacao,
            String descricao) {

        boolean ocorreuExcecao = false;

        try {
            operacao.run();
        } catch (RuntimeException e) {

            ocorreuExcecao = true;

            System.out.println(
                    "Exceção esperada: "
                            + e.getClass().getSimpleName()
            );
        }

        if (!ocorreuExcecao) {
            throw new AssertionError(
                    "FALHOU: deveria lançar exceção - " + descricao
            );
        }

        testesRealizados++;
        System.out.println("PASSOU: " + descricao);
    }
}
