
package br.com.marea.api.enderecoTests;

import br.com.marea.api.ApiApplication;
import br.com.marea.api.dto.enderecoDTOS.EnderecoRequestDTO;
import br.com.marea.api.dto.enderecoDTOS.EnderecoUpdateDTO;
import br.com.marea.api.dto.enderecoDTOS.EnderecoResponseDTO;
import br.com.marea.api.exception.RecursoNaoEncontradoException;
import br.com.marea.api.model.Endereco;
import br.com.marea.api.model.Usuario;
import br.com.marea.api.repository.EnderecoRepository;
import br.com.marea.api.repository.UsuarioRepository;
import br.com.marea.api.service.EnderecoService;
import br.com.marea.api.util.enuns.TipoPerfil;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

import java.util.List;

public class EnderecoServiceTest {

    private static int totalTestes = 0;
    private static int testesAprovados = 0;
    private static int testesFalharam = 0;

    private static EnderecoService enderecoService;
    private static EnderecoRepository enderecoRepository;
    private static UsuarioRepository usuarioRepository;

    private static Usuario usuario;
    private static Usuario outroUsuario;

    private static Long enderecoCasaId;
    private static Long enderecoTrabalhoId;
    private static Long enderecoApartamentoId;

    public static void main(String[] args) {

        SpringApplication app = new SpringApplication(ApiApplication.class);
        app.setDefaultProperties(java.util.Map.of(
                "spring.devtools.restart.enabled", "false"
        ));

        ConfigurableApplicationContext contexto = app.run(args);

        try {
            enderecoService = contexto.getBean(EnderecoService.class);
            enderecoRepository = contexto.getBean(EnderecoRepository.class);
            usuarioRepository = contexto.getBean(UsuarioRepository.class);

            prepararDados();

            testarCadastro();
            testarBuscasSimples();
            testarFiltros();
            testarBuscasDetalhadas();
            testarAtualizacao();
            testarEnderecoPrincipal();
            testarDesativacao();
            testarAtivacao();
            testarExclusao();
            testarValidacoesDeIdentificadores();

            exibirResultado();

        } catch (Exception e) {
            System.out.println("\nERRO GERAL NO TESTE: " + e.getMessage());
            e.printStackTrace();

        } finally {
            limparDados();
            contexto.close();
        }
    }

    // PREPARAÇÃO DOS DADOS

    private static void prepararDados() {

        System.out.println("\n========== PREPARAÇÃO DOS DADOS ==========");

        String identificador = String.valueOf(System.nanoTime());

        usuario = criarUsuario(
                "Usuário Teste",
                "teste" + identificador + "@email.com",
                "11122233344"
        );

        outroUsuario = criarUsuario(
                "Outro Usuário",
                "outro" + identificador + "@email.com",
                "55566677788"
        );

        usuario = usuarioRepository.save(usuario);
        outroUsuario = usuarioRepository.save(outroUsuario);

        System.out.println("Usuários de teste criados.");
    }

    private static Usuario criarUsuario(
            String nome,
            String email,
            String cpf
    ) {
        Usuario usuario = new Usuario();

        usuario.setNome(nome);
        usuario.setEmail(email);
        usuario.setSenhaHash("senhaHashTeste123");
        usuario.setCpf(cpf);
        usuario.setTelefone("11999999999");
        usuario.setTipoPerfil(TipoPerfil.CLIENTE);
        usuario.setAtivo(true);

        return usuario;
    }

    private static EnderecoRequestDTO criarRequest(
            String apelido,
            String destinatario,
            String cep,
            String logradouro,
            String numero,
            String complemento,
            String bairro,
            String cidade,
            String uf,
            boolean principal
    ) {
        EnderecoRequestDTO dto = new EnderecoRequestDTO();

        dto.setApelido(apelido);
        dto.setDestinatario(destinatario);
        dto.setCep(cep);
        dto.setLogradouro(logradouro);
        dto.setNumero(numero);
        dto.setComplemento(complemento);
        dto.setBairro(bairro);
        dto.setCidade(cidade);
        dto.setUf(uf);
        dto.setPrincipal(principal);

        return dto;
    }

    private static EnderecoUpdateDTO criarUpdate(
            String apelido,
            String destinatario,
            String cep,
            String logradouro,
            String numero,
            String complemento,
            String bairro,
            String cidade,
            String uf,
            Boolean principal
    ) {
        EnderecoUpdateDTO dto = new EnderecoUpdateDTO();

        dto.setApelido(apelido);
        dto.setDestinatario(destinatario);
        dto.setCep(cep);
        dto.setLogradouro(logradouro);
        dto.setNumero(numero);
        dto.setComplemento(complemento);
        dto.setBairro(bairro);
        dto.setCidade(cidade);
        dto.setUf(uf);
        dto.setPrincipal(principal);

        return dto;
    }

    // CADASTRO

    private static void testarCadastro() {

        System.out.println("\n========== CADASTRO ==========");

        verificar("Cadastrar endereço residencial", () -> {

            EnderecoResponseDTO resposta = enderecoService.cadastrar(
                    usuario.getId(),
                    criarRequest(
                            "Casa",
                            "Usuário Teste",
                            "12345678",
                            "Rua das Flores",
                            "100",
                            "Casa",
                            "Centro",
                            "São Paulo",
                            "SP",
                            true
                    )
            );

            enderecoCasaId = resposta.getId();

            verificarInterno(resposta.getId() != null,
                    "Endereço recebeu ID");

            verificarInterno(resposta.isPrincipal(),
                    "Endereço residencial definido como principal");
        });

        verificar("Cadastrar segundo endereço", () -> {

            EnderecoResponseDTO resposta = enderecoService.cadastrar(
                    usuario.getId(),
                    criarRequest(
                            "Trabalho",
                            "Usuário Teste",
                            "87654321",
                            "Avenida Brasil",
                            "200",
                            null,
                            "Jardim",
                            "São Paulo",
                            "SP",
                            false
                    )
            );

            enderecoTrabalhoId = resposta.getId();

            verificarInterno(resposta.getId() != null,
                    "Segundo endereço cadastrado");

            verificarInterno(!resposta.isPrincipal(),
                    "Segundo endereço não é principal");
        });

        verificar("Cadastrar terceiro endereço", () -> {

            EnderecoResponseDTO resposta = enderecoService.cadastrar(
                    usuario.getId(),
                    criarRequest(
                            "Apartamento",
                            "Usuário Teste",
                            "11111111",
                            "Rua Central",
                            "300",
                            "Bloco A",
                            "Vila Nova",
                            "Campinas",
                            "SP",
                            false
                    )
            );

            enderecoApartamentoId = resposta.getId();

            verificarInterno(resposta.getId() != null,
                    "Terceiro endereço cadastrado");
        });

        verificarFalha(
                "Impedir cadastro com usuário inexistente",
                RecursoNaoEncontradoException.class,
                () -> enderecoService.cadastrar(
                        999999L,
                        criarRequest(
                                "Casa",
                                "Teste",
                                "12345678",
                                "Rua A",
                                "10",
                                null,
                                "Centro",
                                "São Paulo",
                                "SP",
                                false
                        )
                )
        );

        verificarFalha(
                "Impedir cadastro com usuário inativo",
                IllegalArgumentException.class,
                () -> {
                    usuario.setAtivo(false);
                    usuarioRepository.save(usuario);

                    try {
                        enderecoService.cadastrar(
                                usuario.getId(),
                                criarRequest(
                                        "Casa",
                                        "Teste",
                                        "12345678",
                                        "Rua A",
                                        "10",
                                        null,
                                        "Centro",
                                        "São Paulo",
                                        "SP",
                                        false
                                )
                        );
                    } finally {
                        usuario.setAtivo(true);
                        usuarioRepository.save(usuario);
                    }
                }
        );

        verificarFalha(
                "Impedir cadastro com DTO nulo",
                RuntimeException.class,
                () -> enderecoService.cadastrar(usuario.getId(), null)
        );

        verificarFalha(
                "Impedir cadastro com ID nulo",
                RuntimeException.class,
                () -> enderecoService.cadastrar(null, criarRequest(
                        "Casa", "Teste", "12345678", "Rua A",
                        "10", null, "Centro", "São Paulo", "SP", false
                ))
        );
    }

    // BUSCAS SIMPLES

    private static void testarBuscasSimples() {

        System.out.println("\n========== BUSCAS SIMPLES ==========");

        verificar("Buscar endereço pelo usuário e ID", () -> {

            EnderecoResponseDTO resposta =
                    enderecoService.buscarPorUsuarioEId(
                            usuario.getId(),
                            enderecoCasaId
                    );

            verificarInterno(resposta.getId().equals(enderecoCasaId),
                    "Endereço encontrado corretamente");
        });

        verificar("Listar endereços do usuário", () -> {

            List<EnderecoResponseDTO> lista =
                    enderecoService.buscarPorUsuario(usuario.getId());

            verificarInterno(lista.size() == 3,
                    "Usuário possui três endereços");
        });

        verificar("Buscar endereço principal", () -> {

            EnderecoResponseDTO resposta =
                    enderecoService.buscarPrincipalPorUsuario(usuario.getId());

            verificarInterno(resposta.isPrincipal(),
                    "Endereço retornado é principal");

            verificarInterno(resposta.getId().equals(enderecoCasaId),
                    "Endereço principal correto");
        });

        verificarFalha(
                "Impedir busca de endereço inexistente",
                RecursoNaoEncontradoException.class,
                () -> enderecoService.buscarPorUsuarioEId(
                        usuario.getId(),
                        999999L
                )
        );

        verificarFalha(
                "Impedir consulta com usuário inexistente",
                RecursoNaoEncontradoException.class,
                () -> enderecoService.buscarPorUsuario(999999L)
        );
    }

    // FILTROS

    private static void testarFiltros() {

        System.out.println("\n========== FILTROS ==========");

        verificar("Filtrar endereços ativos", () -> {

            List<EnderecoResponseDTO> lista =
                    enderecoService.filtrarPorAtivo(usuario.getId(), true);

            verificarInterno(lista.size() == 3,
                    "Três endereços ativos encontrados");
        });

        verificar("Filtrar por CEP", () -> {

            List<EnderecoResponseDTO> lista =
                    enderecoService.filtrarPorCep("12345678");

            verificarInterno(!lista.isEmpty(),
                    "Endereço encontrado pelo CEP");
        });

        verificar("Filtrar por cidade", () -> {

            List<EnderecoResponseDTO> lista =
                    enderecoService.filtrarPorCidade("São Paulo");

            verificarInterno(!lista.isEmpty(),
                    "Endereço encontrado pela cidade");
        });

        verificar("Filtrar por UF", () -> {

            List<EnderecoResponseDTO> lista =
                    enderecoService.filtrarPorUf("SP");

            verificarInterno(!lista.isEmpty(),
                    "Endereços encontrados pela UF");
        });

        verificarFalha(
                "Impedir filtro por CEP inválido",
                IllegalArgumentException.class,
                () -> enderecoService.filtrarPorCep("123")
        );

        verificarFalha(
                "Impedir filtro por cidade vazia",
                IllegalArgumentException.class,
                () -> enderecoService.filtrarPorCidade(" ")
        );

        verificarFalha(
                "Impedir filtro por UF inválida",
                IllegalArgumentException.class,
                () -> enderecoService.filtrarPorUf("SÃO")
        );
    }

    // BUSCAS DETALHADAS

    private static void testarBuscasDetalhadas() {

        System.out.println("\n========== BUSCAS DETALHADAS ==========");

        verificar("Buscar endereço detalhado por ID", () -> {

            var resposta = enderecoService.buscarDetalhadoPorId(
                    usuario.getId(),
                    enderecoCasaId
            );

            verificarInterno(resposta.getId().equals(enderecoCasaId),
                    "Endereço detalhado encontrado");
        });

        verificar("Listar todos os endereços detalhados", () -> {

            var lista = enderecoService.listarTodosDetalhados(
                    usuario.getId()
            );

            verificarInterno(lista.size() == 3,
                    "Três endereços detalhados encontrados");
        });

        verificar("Filtrar endereços detalhados por ativo", () -> {

            var lista = enderecoService.filtrarDetalhadosPorAtivo(
                    usuario.getId(),
                    true
            );

            verificarInterno(lista.size() == 3,
                    "Três endereços ativos encontrados");
        });
    }

    // ATUALIZAÇÃO

    private static void testarAtualizacao() {

        System.out.println("\n========== ATUALIZAÇÃO ==========");

        verificar("Atualizar endereço", () -> {

            EnderecoUpdateDTO dto = criarUpdate(
                    "Casa atualizada",
                    "Usuário Teste",
                    "12345678",
                    "Rua das Flores",
                    "150",
                    "Fundos",
                    "Centro",
                    "São Paulo",
                    "SP",
                    true
            );

            EnderecoResponseDTO resposta = enderecoService.atualizar(
                    usuario.getId(),
                    enderecoCasaId,
                    dto
            );

            verificarInterno(
                    resposta.getNumero().equals("150"),
                    "Número atualizado"
            );

            verificarInterno(
                    resposta.getApelido().equals("Casa atualizada"),
                    "Apelido atualizado"
            );
        });

        verificarFalha(
                "Impedir atualização com DTO nulo",
                RuntimeException.class,
                () -> enderecoService.atualizar(
                        usuario.getId(),
                        enderecoCasaId,
                        null
                )
        );

        verificarFalha(
                "Impedir atualização de endereço inexistente",
                RecursoNaoEncontradoException.class,
                () -> enderecoService.atualizar(
                        usuario.getId(),
                        999999L,
                        criarUpdate(
                                "Casa", "Teste", "12345678",
                                "Rua A", "10", null,
                                "Centro", "São Paulo", "SP", false
                        )
                )
        );

        verificarFalha(
                "Impedir atualização por outro usuário",
                IllegalArgumentException.class,
                () -> enderecoService.atualizar(
                        outroUsuario.getId(),
                        enderecoCasaId,
                        criarUpdate(
                                "Casa", "Teste", "12345678",
                                "Rua A", "10", null,
                                "Centro", "São Paulo", "SP", false
                        )
                )
        );

        verificarFalha(
                "Impedir atualização de endereço inativo",
                IllegalArgumentException.class,
                () -> {
                    enderecoService.desativar(
                            usuario.getId(),
                            enderecoApartamentoId
                    );

                    try {
                        enderecoService.atualizar(
                                usuario.getId(),
                                enderecoApartamentoId,
                                criarUpdate(
                                        "Apartamento", "Teste", "11111111",
                                        "Rua A", "10", null,
                                        "Centro", "Campinas", "SP", false
                                )
                        );
                    } finally {
                        enderecoService.ativar(
                                usuario.getId(),
                                enderecoApartamentoId
                        );
                    }
                }
        );
    }

    // ENDEREÇO PRINCIPAL

    private static void testarEnderecoPrincipal() {

        System.out.println("\n========== ENDEREÇO PRINCIPAL ==========");

        verificar("Definir outro endereço como principal", () -> {

            EnderecoResponseDTO resposta =
                    enderecoService.definirPrincipal(
                            usuario.getId(),
                            enderecoTrabalhoId
                    );

            verificarInterno(resposta.isPrincipal(),
                    "Novo endereço definido como principal");

            Endereco antigo = enderecoRepository.findById(enderecoCasaId)
                    .orElseThrow();

            verificarInterno(!antigo.isPrincipal(),
                    "Principal anterior deixou de ser principal");
        });

        verificar("Garantir apenas um endereço principal", () -> {

            long quantidade = enderecoRepository.findByUsuarioId(usuario.getId())
                    .stream()
                    .filter(Endereco::isPrincipal)
                    .count();

            verificarInterno(quantidade == 1,
                    "Usuário possui exatamente um endereço principal");
        });

        verificarFalha(
                "Impedir definir novamente o mesmo principal",
                IllegalArgumentException.class,
                () -> enderecoService.definirPrincipal(
                        usuario.getId(),
                        enderecoTrabalhoId
                )
        );

        verificarFalha(
                "Impedir definir endereço de outro usuário como principal",
                IllegalArgumentException.class,
                () -> enderecoService.definirPrincipal(
                        outroUsuario.getId(),
                        enderecoTrabalhoId
                )
        );
    }

    // DESATIVAÇÃO

    private static void testarDesativacao() {

        System.out.println("\n========== DESATIVAÇÃO ==========");

        verificar("Desativar endereço", () -> {

            EnderecoResponseDTO resposta = enderecoService.desativar(
                    usuario.getId(),
                    enderecoTrabalhoId
            );

            Endereco endereco = enderecoRepository
                    .findById(enderecoTrabalhoId)
                    .orElseThrow();

            verificarInterno(!endereco.isAtivo(),
                    "Endereço ficou inativo");

            verificarInterno(!endereco.isPrincipal(),
                    "Endereço deixou de ser principal");
        });

        verificarFalha(
                "Impedir desativar endereço já desativado",
                IllegalArgumentException.class,
                () -> enderecoService.desativar(
                        usuario.getId(),
                        enderecoTrabalhoId
                )
        );
    }

    // ATIVAÇÃO

    private static void testarAtivacao() {

        System.out.println("\n========== ATIVAÇÃO ==========");

        verificar("Ativar endereço", () -> {

            EnderecoResponseDTO resposta = enderecoService.ativar(
                    usuario.getId(),
                    enderecoTrabalhoId
            );

            Endereco endereco = enderecoRepository
                    .findById(enderecoTrabalhoId)
                    .orElseThrow();

            verificarInterno(endereco.isAtivo(),
                    "Endereço voltou a ficar ativo");

            verificarInterno(!endereco.isPrincipal(),
                    "Endereço reativado não voltou automaticamente a ser principal");
        });

        verificarFalha(
                "Impedir ativar endereço já ativo",
                IllegalArgumentException.class,
                () -> enderecoService.ativar(
                        usuario.getId(),
                        enderecoTrabalhoId
                )
        );
    }

    // EXCLUSÃO

    private static void testarExclusao() {

        System.out.println("\n========== EXCLUSÃO ==========");

        verificar("Excluir endereço", () -> {

            enderecoService.excluir(
                    usuario.getId(),
                    enderecoApartamentoId
            );

            verificarInterno(
                    !enderecoRepository.existsById(enderecoApartamentoId),
                    "Endereço removido do banco"
            );
        });

        verificarFalha(
                "Impedir excluir endereço inexistente",
                RecursoNaoEncontradoException.class,
                () -> enderecoService.excluir(
                        usuario.getId(),
                        999999L
                )
        );

        verificarFalha(
                "Impedir excluir endereço de outro usuário",
                IllegalArgumentException.class,
                () -> enderecoService.excluir(
                        outroUsuario.getId(),
                        enderecoCasaId
                )
        );
    }

    // VALIDAÇÕES DE IDENTIFICADORES

    private static void testarValidacoesDeIdentificadores() {

        System.out.println("\n========== IDENTIFICADORES ==========");

        verificarFalha(
                "Impedir busca com ID de usuário nulo",
                RuntimeException.class,
                () -> enderecoService.buscarPorUsuario(null)
        );

        verificarFalha(
                "Impedir busca com ID de endereço nulo",
                RuntimeException.class,
                () -> enderecoService.buscarPorUsuarioEId(
                        usuario.getId(),
                        null
                )
        );

        verificarFalha(
                "Impedir busca com ID negativo",
                RuntimeException.class,
                () -> enderecoService.buscarPorUsuarioEId(
                        usuario.getId(),
                        -1L
                )
        );
    }

    // VERIFICAÇÕES

    private static void verificar(String descricao, Runnable teste) {

        totalTestes++;

        try {
            teste.run();

            testesAprovados++;

            System.out.println("[PASSOU] " + descricao);

        } catch (Throwable e) {

            testesFalharam++;

            System.out.println("[FALHOU] " + descricao);
            System.out.println("Motivo: " + e.getMessage());
        }
    }

    private static void verificarFalha(
            String descricao,
            Class<? extends Throwable> excecaoEsperada,
            Runnable teste
    ) {
        totalTestes++;

        try {
            teste.run();

            testesFalharam++;

            System.out.println("[FALHOU] " + descricao);
            System.out.println("Motivo: nenhuma exceção foi lançada");

        } catch (Throwable e) {

            if (excecaoEsperada.isInstance(e)) {

                testesAprovados++;

                System.out.println("[PASSOU] " + descricao);

            } else {

                testesFalharam++;

                System.out.println("[FALHOU] " + descricao);
                System.out.println(
                        "Exceção esperada: " + excecaoEsperada.getSimpleName()
                );
                System.out.println(
                        "Exceção recebida: " + e.getClass().getSimpleName()
                );
                System.out.println("Motivo: " + e.getMessage());
            }
        }
    }

    private static void verificarInterno(
            boolean condicao,
            String descricao
    ) {
        if (!condicao) {
            throw new AssertionError(descricao);
        }
    }

    // RESULTADO FINAL

    private static void exibirResultado() {

        System.out.println("\n======================================");
        System.out.println("       RESULTADO DOS TESTES");
        System.out.println("======================================");

        System.out.println("Total de testes: " + totalTestes);
        System.out.println("Aprovados: " + testesAprovados);
        System.out.println("Falharam: " + testesFalharam);

        if (testesFalharam == 0) {
            System.out.println("\nTODOS OS TESTES PASSARAM!");
        } else {
            System.out.println("\nEXISTEM TESTES QUE PRECISAM DE AJUSTE.");
        }

        System.out.println("======================================");
    }

    // LIMPEZA DOS DADOS

    private static void limparDados() {

        if (usuario == null || outroUsuario == null
                || usuarioRepository == null || enderecoRepository == null) {
            return;
        }

        try {
            enderecoRepository.deleteAll(
                    enderecoRepository.findByUsuarioId(usuario.getId())
            );

            enderecoRepository.deleteAll(
                    enderecoRepository.findByUsuarioId(outroUsuario.getId())
            );

            usuarioRepository.delete(usuario);
            usuarioRepository.delete(outroUsuario);

            System.out.println("\nDados de teste removidos.");

        } catch (Exception e) {
            System.out.println(
                    "\nNão foi possível limpar os dados de teste: "
                            + e.getMessage()
            );
        }
    }
}
