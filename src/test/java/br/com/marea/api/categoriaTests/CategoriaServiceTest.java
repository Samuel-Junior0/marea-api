
package br.com.marea.api.categoriaTests;

import br.com.marea.api.ApiApplication;
import br.com.marea.api.dto.CategoriaDTOS.CategoriaRequestDTO;
import br.com.marea.api.dto.CategoriaDTOS.CategoriaUpdateDTO;
import br.com.marea.api.dto.CategoriaDTOS.CategoriaResponseDTO;
import br.com.marea.api.dto.CategoriaDTOS.CategoriaDetalhadaResponseDTO;

import br.com.marea.api.exception.InformacaoJaCadastradaException;
import br.com.marea.api.exception.RecursoNaoEncontradoException;

import br.com.marea.api.model.Categoria;
import br.com.marea.api.repository.CategoriaRepository;
import br.com.marea.api.service.CategoriaService;

import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class CategoriaServiceTest {

    private static int testesRealizados = 0;

    private static String identificador;

    private static CategoriaService categoriaService;
    private static CategoriaRepository categoriaRepository;

    private static Long idCategoria1;
    private static Long idCategoria2;

    public static void main(String[] args) {

        SpringApplication app = new SpringApplication(ApiApplication.class);

        app.setDefaultProperties(Map.of(
                "spring.devtools.restart.enabled", "false"
        ));

        try (ConfigurableApplicationContext context = app.run()) {

            categoriaService = context.getBean(CategoriaService.class);
            categoriaRepository = context.getBean(CategoriaRepository.class);

            identificador = UUID.randomUUID()
                    .toString()
                    .substring(0, 8);

            executarTestes();

        } catch (Exception e) {

            System.out.println("\nERRO DURANTE A EXECUÇÃO DOS TESTES");
            e.printStackTrace();

        } finally {

            limparDados();
        }
    }

    // ==========================================
    // EXECUTAR TESTES
    // ==========================================

    private static void executarTestes() {

        System.out.println("\n========================================");
        System.out.println(" TESTES DE REGRAS DE NEGÓCIO - CATEGORIA");
        System.out.println("========================================");

        try {

            testarCadastro();

            testarBuscasSimples();

            testarFiltrosSimples();

            testarBuscasDetalhadas();

            testarListagensDetalhadas();

            testarFiltrosDetalhados();

            testarAtualizacao();

            testarDesativacao();

            testarAtivacao();

            testarExclusao();

            testarIdsInvalidos();

        } catch (Exception e) {

            System.out.println("\nERRO INESPERADO:");
            e.printStackTrace();

        }

        System.out.println("\n========================================");
        System.out.println(" RESULTADO FINAL");
        System.out.println("========================================");

        System.out.println("Testes realizados: " + testesRealizados);

        System.out.println("========================================");
    }

    // ==========================================
    // CADASTRO
    // ==========================================

    private static void testarCadastro() {

        System.out.println("\n--- CADASTRO ---");

        CategoriaRequestDTO dto1 = novoRequest(
                "Teste Categoria " + identificador + " Moda",
                "teste-moda-" + identificador,
                "Categoria de teste de moda"
        );

        CategoriaResponseDTO categoria1 = categoriaService.cadastrar(dto1);

        idCategoria1 = categoria1.getId();

        verificar(
                categoria1.getId() != null,
                "Cadastrar categoria com sucesso"
        );

        verificar(
                categoria1.getNome().equals(dto1.getNome().trim()),
                "Cadastrar com nome correto"
        );

        verificar(
                categoria1.getSlug().equals(dto1.getSlug().trim()),
                "Cadastrar com slug correto"
        );

        verificar(
                categoria1.isAtivo(),
                "Nova categoria deve ser criada ativa"
        );

        verificar(
                categoria1.getDescricao().equals(dto1.getDescricao()),
                "Cadastrar descrição corretamente"
        );

        CategoriaRequestDTO dto2 = novoRequest(
                "Teste Categoria " + identificador + " Calcados",
                "teste-calcados-" + identificador,
                "Categoria de teste de calçados"
        );

        CategoriaResponseDTO categoria2 = categoriaService.cadastrar(dto2);

        idCategoria2 = categoria2.getId();

        verificar(
                categoria2.getId() != null
                        && !categoria2.getId().equals(idCategoria1),
                "Cadastrar segunda categoria com ID diferente"
        );

        verificarFalha(
                RuntimeException.class,
                () -> categoriaService.cadastrar(null),
                "Impedir cadastro com DTO nulo"
        );

        verificarFalha(
                RuntimeException.class,
                () -> categoriaService.cadastrar(
                        novoRequest(null, "slug-teste-" + identificador, "Descrição")),
                "Impedir cadastro sem nome"
        );

        verificarFalha(
                RuntimeException.class,
                () -> categoriaService.cadastrar(
                        novoRequest("   ", "slug-teste-" + identificador, "Descrição")),
                "Impedir cadastro com nome vazio"
        );

        verificarFalha(
                RuntimeException.class,
                () -> categoriaService.cadastrar(
                        novoRequest("Categoria Teste", null, "Descrição")),
                "Impedir cadastro sem slug"
        );

        verificarFalha(
                RuntimeException.class,
                () -> categoriaService.cadastrar(
                        novoRequest("Categoria Teste", "   ", "Descrição")),
                "Impedir cadastro com slug vazio"
        );

        verificarFalha(
                InformacaoJaCadastradaException.class,
                () -> categoriaService.cadastrar(
                        novoRequest(
                                dto1.getNome().toUpperCase(),
                                "outro-slug-" + identificador,
                                "Descrição")),
                "Impedir cadastro com nome duplicado"
        );

        verificarFalha(
                InformacaoJaCadastradaException.class,
                () -> categoriaService.cadastrar(
                        novoRequest(
                                "Outro nome " + identificador,
                                dto1.getSlug(),
                                "Descrição")),
                "Impedir cadastro com slug duplicado"
        );
    }

    // ==========================================
    // BUSCAS SIMPLES
    // ==========================================

    private static void testarBuscasSimples() {

        System.out.println("\n--- BUSCAS SIMPLES ---");

        Categoria categoria = categoriaService.buscarPorNome(
                "Teste Categoria " + identificador + " Moda"
        );

        verificar(
                categoria.getId().equals(idCategoria1),
                "Buscar categoria pelo nome"
        );

        Categoria categoriaSlug = categoriaService.buscarPorSlug(
                "teste-moda-" + identificador
        );

        verificar(
                categoriaSlug.getId().equals(idCategoria1),
                "Buscar categoria pelo slug"
        );

        verificarFalha(
                RecursoNaoEncontradoException.class,
                () -> categoriaService.buscarPorNome(
                        "Nome inexistente " + identificador),
                "Impedir busca por nome inexistente"
        );

        verificarFalha(
                RecursoNaoEncontradoException.class,
                () -> categoriaService.buscarPorSlug(
                        "slug-inexistente-" + identificador),
                "Impedir busca por slug inexistente"
        );

        verificarFalha(
                RuntimeException.class,
                () -> categoriaService.buscarPorNome(null),
                "Impedir busca por nome nulo"
        );

        verificarFalha(
                RuntimeException.class,
                () -> categoriaService.buscarPorNome("   "),
                "Impedir busca por nome vazio"
        );

        verificarFalha(
                RuntimeException.class,
                () -> categoriaService.buscarPorSlug(null),
                "Impedir busca por slug nulo"
        );

        verificarFalha(
                RuntimeException.class,
                () -> categoriaService.buscarPorSlug("   "),
                "Impedir busca por slug vazio"
        );
    }

    // ==========================================
    // FILTROS SIMPLES
    // ==========================================

    private static void testarFiltrosSimples() {

        System.out.println("\n--- FILTROS SIMPLES ---");

        List<Categoria> porNome = categoriaService.filtrarPorNome(
                identificador
        );

        verificar(
                porNome.stream().anyMatch(
                        c -> c.getId().equals(idCategoria1)),
                "Filtrar categorias pelo nome"
        );

        List<Categoria> ativos = categoriaService.filtrarPorAtivo(true);

        verificar(
                ativos.stream().anyMatch(
                        c -> c.getId().equals(idCategoria1)),
                "Filtrar categorias ativas"
        );

        List<Categoria> inativos = categoriaService.filtrarPorAtivo(false);

        verificar(
                inativos.stream().noneMatch(
                        c -> c.getId().equals(idCategoria1)),
                "Categoria recém-cadastrada não deve estar inativa"
        );

        verificarFalha(
                RuntimeException.class,
                () -> categoriaService.filtrarPorNome(null),
                "Impedir filtro por nome nulo"
        );

        verificarFalha(
                RuntimeException.class,
                () -> categoriaService.filtrarPorNome("   "),
                "Impedir filtro por nome vazio"
        );
    }

    // ==========================================
    // BUSCAS DETALHADAS
    // ==========================================

    private static void testarBuscasDetalhadas() {

        System.out.println("\n--- BUSCAS DETALHADAS ---");

        CategoriaDetalhadaResponseDTO porId =
                categoriaService.buscarDetalhadaPorId(idCategoria1);

        verificar(
                porId.getId().equals(idCategoria1),
                "Buscar categoria detalhada por ID"
        );

        verificar(
                porId.getCriadoEm() != null,
                "Categoria detalhada deve apresentar data de criação"
        );

        verificar(
                porId.getNome() != null,
                "Categoria detalhada deve apresentar nome"
        );

        CategoriaDetalhadaResponseDTO porNome =
                categoriaService.buscarDetalhadaPorNome(
                        "Teste Categoria " + identificador + " Moda"
                );

        verificar(
                porNome.getId().equals(idCategoria1),
                "Buscar categoria detalhada por nome"
        );

        CategoriaDetalhadaResponseDTO porSlug =
                categoriaService.buscarDetalhadaPorSlug(
                        "teste-moda-" + identificador
                );

        verificar(
                porSlug.getId().equals(idCategoria1),
                "Buscar categoria detalhada por slug"
        );

        verificarFalha(
                RecursoNaoEncontradoException.class,
                () -> categoriaService.buscarDetalhadaPorId(Long.MAX_VALUE),
                "Impedir busca detalhada por ID inexistente"
        );

        verificarFalha(
                RuntimeException.class,
                () -> categoriaService.buscarDetalhadaPorId(null),
                "Impedir busca detalhada por ID nulo"
        );
    }

    // ==========================================
    // LISTAGENS DETALHADAS E SIMPLES
    // ==========================================

    private static void testarListagensDetalhadas() {

        System.out.println("\n--- LISTAGENS ---");

        List<CategoriaResponseDTO> simples =
                categoriaService.listarTodas();

        verificar(
                simples.stream().anyMatch(
                        c -> c.getId().equals(idCategoria1)),
                "Listar todas as categorias simples"
        );

        List<CategoriaDetalhadaResponseDTO> detalhadas =
                categoriaService.listarTodasDetalhadas();

        verificar(
                detalhadas.stream().anyMatch(
                        c -> c.getId().equals(idCategoria1)),
                "Listar todas as categorias detalhadas"
        );

        verificar(
                detalhadas.stream().anyMatch(
                        c -> c.getId().equals(idCategoria2)),
                "Listagem detalhada deve incluir segunda categoria"
        );

        CategoriaResponseDTO simplesPorId =
                categoriaService.buscarSimplesPorId(idCategoria1);

        verificar(
                simplesPorId.getId().equals(idCategoria1),
                "Buscar categoria simples por ID"
        );
    }

    // ==========================================
    // FILTROS DETALHADOS
    // ==========================================

    private static void testarFiltrosDetalhados() {

        System.out.println("\n--- FILTROS DETALHADOS ---");

        List<CategoriaDetalhadaResponseDTO> porNome =
                categoriaService.filtrarDetalhadasPorNome(identificador);

        verificar(
                porNome.stream().anyMatch(
                        c -> c.getId().equals(idCategoria1)),
                "Filtrar detalhadas por nome"
        );

        List<CategoriaDetalhadaResponseDTO> porAtivo =
                categoriaService.filtrarDetalhadasPorAtivo(true);

        verificar(
                porAtivo.stream().anyMatch(
                        c -> c.getId().equals(idCategoria1)),
                "Filtrar detalhadas por situação ativa"
        );

        Instant inicio = Instant.now().minusSeconds(3600);
        Instant fim = Instant.now().plusSeconds(3600);

        List<CategoriaDetalhadaResponseDTO> porCriacao =
                categoriaService.filtrarDetalhadasPorCriacao(inicio, fim);

        verificar(
                porCriacao.stream().anyMatch(
                        c -> c.getId().equals(idCategoria1)),
                "Filtrar detalhadas por período de criação"
        );

        List<CategoriaDetalhadaResponseDTO> porAtualizacao =
                categoriaService.filtrarDetalhadasPorAtualizacao(inicio, fim);

        verificar(
                porAtualizacao.stream().anyMatch(
                        c -> c.getId().equals(idCategoria1)),
                "Filtrar detalhadas por período de atualização"
        );

        verificarFalha(
                RuntimeException.class,
                () -> categoriaService.filtrarDetalhadasPorNome(null),
                "Impedir filtro detalhado com nome nulo"
        );

        verificarFalha(
                RuntimeException.class,
                () -> categoriaService.filtrarDetalhadasPorCriacao(fim, inicio),
                "Impedir período de criação invertido"
        );

        verificarFalha(
                RuntimeException.class,
                () -> categoriaService.filtrarDetalhadasPorAtualizacao(fim, inicio),
                "Impedir período de atualização invertido"
        );
    }

    // ==========================================
    // ATUALIZAÇÃO
    // ==========================================

    private static void testarAtualizacao() {

        System.out.println("\n--- ATUALIZAÇÃO ---");

        CategoriaUpdateDTO dto = novoUpdate(
                "Categoria Atualizada " + identificador,
                "categoria-atualizada-" + identificador,
                "Descrição atualizada"
        );

        CategoriaResponseDTO atualizado =
                categoriaService.atualizar(idCategoria1, dto);

        verificar(
                atualizado.getNome().equals(dto.getNome()),
                "Atualizar nome da categoria"
        );

        verificar(
                atualizado.getSlug().equals(dto.getSlug()),
                "Atualizar slug da categoria"
        );

        verificar(
                atualizado.getDescricao().equals(dto.getDescricao()),
                "Atualizar descrição da categoria"
        );

        verificar(
                atualizado.isAtivo(),
                "Atualização não deve alterar situação da categoria"
        );

        // Permitir manter o próprio nome e slug.

        CategoriaUpdateDTO mesmoDados = novoUpdate(
                dto.getNome(),
                dto.getSlug(),
                dto.getDescricao()
        );

        verificar(
                categoriaService.atualizar(idCategoria1, mesmoDados)
                        .getId().equals(idCategoria1),
                "Permitir atualização mantendo nome e slug atuais"
        );

        // Impedir nome duplicado.

        verificarFalha(
                InformacaoJaCadastradaException.class,
                () -> categoriaService.atualizar(
                        idCategoria1,
                        novoUpdate(
                                "Teste Categoria " + identificador + " Calcados",
                                "slug-novo-" + identificador,
                                "Descrição")),
                "Impedir atualização com nome de outra categoria"
        );

        // Impedir slug duplicado.

        verificarFalha(
                InformacaoJaCadastradaException.class,
                () -> categoriaService.atualizar(
                        idCategoria1,
                        novoUpdate(
                                "Nome novo " + identificador,
                                "teste-calcados-" + identificador,
                                "Descrição")),
                "Impedir atualização com slug de outra categoria"
        );

        verificarFalha(
                RuntimeException.class,
                () -> categoriaService.atualizar(idCategoria1, null),
                "Impedir atualização com DTO nulo"
        );

        verificarFalha(
                RuntimeException.class,
                () -> categoriaService.atualizar(
                        idCategoria1,
                        novoUpdate(null, "slug-valido", "Descrição")),
                "Impedir atualização sem nome"
        );

        verificarFalha(
                RuntimeException.class,
                () -> categoriaService.atualizar(
                        idCategoria1,
                        novoUpdate("Nome válido", null, "Descrição")),
                "Impedir atualização sem slug"
        );

        verificarFalha(
                RecursoNaoEncontradoException.class,
                () -> categoriaService.atualizar(
                        Long.MAX_VALUE,
                        novoUpdate("Nome", "slug", "Descrição")),
                "Impedir atualização de categoria inexistente"
        );
    }

    // ==========================================
    // DESATIVAÇÃO
    // ==========================================

    private static void testarDesativacao() {

        System.out.println("\n--- DESATIVAÇÃO ---");

        CategoriaResponseDTO desativada =
                categoriaService.desativar(idCategoria1);

        verificar(
                !desativada.isAtivo(),
                "Desativar categoria"
        );

        verificar(
                !categoriaRepository.findById(idCategoria1)
                        .orElseThrow().isAtivo(),
                "Persistir desativação no banco"
        );

        verificarFalha(
                IllegalArgumentException.class,
                () -> categoriaService.desativar(idCategoria1),
                "Impedir desativação de categoria já desativada"
        );

        verificarFalha(
                RecursoNaoEncontradoException.class,
                () -> categoriaService.desativar(Long.MAX_VALUE),
                "Impedir desativação de categoria inexistente"
        );
    }

    // ==========================================
    // ATIVAÇÃO
    // ==========================================

    private static void testarAtivacao() {

        System.out.println("\n--- ATIVAÇÃO ---");

        CategoriaResponseDTO ativada =
                categoriaService.ativar(idCategoria1);

        verificar(
                ativada.isAtivo(),
                "Ativar categoria"
        );

        verificar(
                categoriaRepository.findById(idCategoria1)
                        .orElseThrow().isAtivo(),
                "Persistir ativação no banco"
        );

        verificarFalha(
                IllegalArgumentException.class,
                () -> categoriaService.ativar(idCategoria1),
                "Impedir ativação de categoria já ativa"
        );

        verificarFalha(
                RecursoNaoEncontradoException.class,
                () -> categoriaService.ativar(Long.MAX_VALUE),
                "Impedir ativação de categoria inexistente"
        );
    }

    // ==========================================
    // EXCLUSÃO
    // ==========================================

    private static void testarExclusao() {

        System.out.println("\n--- EXCLUSÃO ---");

        categoriaService.excluir(idCategoria2);

        verificar(
                !categoriaRepository.existsById(idCategoria2),
                "Excluir categoria definitivamente"
        );

        verificarFalha(
                RecursoNaoEncontradoException.class,
                () -> categoriaService.excluir(idCategoria2),
                "Impedir exclusão de categoria inexistente"
        );

        verificarFalha(
                RuntimeException.class,
                () -> categoriaService.excluir(null),
                "Impedir exclusão com ID nulo"
        );

        verificarFalha(
                RecursoNaoEncontradoException.class,
                () -> categoriaService.excluir(Long.MAX_VALUE),
                "Impedir exclusão com ID inexistente"
        );
    }

    // ==========================================
    // IDS INVÁLIDOS
    // ==========================================

    private static void testarIdsInvalidos() {

        System.out.println("\n--- IDS INVÁLIDOS ---");

        verificarFalha(
                RuntimeException.class,
                () -> categoriaService.buscarDetalhadaPorId(-1L),
                "Impedir busca com ID negativo"
        );

        verificarFalha(
                RuntimeException.class,
                () -> categoriaService.buscarSimplesPorId(0L),
                "Impedir busca com ID zero"
        );

        verificarFalha(
                RuntimeException.class,
                () -> categoriaService.desativar(null),
                "Impedir desativação com ID nulo"
        );

        verificarFalha(
                RuntimeException.class,
                () -> categoriaService.ativar(-1L),
                "Impedir ativação com ID negativo"
        );
    }

    // ==========================================
    // MÉTODOS AUXILIARES
    // ==========================================

    // CRIAR DTO DE CADASTRO
    private static CategoriaRequestDTO novoRequest(
            String nome,
            String slug,
            String descricao) {

        CategoriaRequestDTO dto = new CategoriaRequestDTO();

        dto.setNome(nome);
        dto.setSlug(slug);
        dto.setDescricao(descricao);

        return dto;
    }

    // CRIAR DTO DE ATUALIZAÇÃO
    private static CategoriaUpdateDTO novoUpdate(
            String nome,
            String slug,
            String descricao) {

        CategoriaUpdateDTO dto = new CategoriaUpdateDTO();

        dto.setNome(nome);
        dto.setSlug(slug);
        dto.setDescricao(descricao);

        return dto;
    }

    // VERIFICAR RESULTADO
    private static void verificar(boolean condicao, String descricao) {

        testesRealizados++;

        if (!condicao) {
            throw new AssertionError("FALHOU: " + descricao);
        }

        System.out.println("PASSOU: " + descricao);
    }

    // VERIFICAR FALHA ESPERADA
    private static void verificarFalha(
            Class<? extends RuntimeException> tipoEsperado,
            Runnable operacao,
            String descricao) {

        testesRealizados++;

        try {

            operacao.run();

            throw new AssertionError(
                    "FALHOU: " + descricao + " - nenhuma exceção foi lançada");

        } catch (AssertionError e) {

            throw e;

        } catch (RuntimeException e) {

            if (!tipoEsperado.isInstance(e)) {

                throw new AssertionError(
                        "FALHOU: " + descricao
                                + " - exceção inesperada: "
                                + e.getClass().getSimpleName(),
                        e
                );
            }

            System.out.println(
                    "PASSOU: " + descricao
                            + " (Exceção esperada: "
                            + e.getClass().getSimpleName() + ")"
            );
        }
    }

    // LIMPAR DADOS DOS TESTES
    private static void limparDados() {

        if (categoriaRepository == null) {
            return;
        }

        System.out.println("\n--- LIMPEZA DOS DADOS DE TESTE ---");

        if (idCategoria1 != null
                && categoriaRepository.existsById(idCategoria1)) {

            categoriaRepository.deleteById(idCategoria1);

            System.out.println("Categoria 1 removida.");
        }

        if (idCategoria2 != null
                && categoriaRepository.existsById(idCategoria2)) {

            categoriaRepository.deleteById(idCategoria2);

            System.out.println("Categoria 2 removida.");
        }
    }
}
