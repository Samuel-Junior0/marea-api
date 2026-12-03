package br.com.marea.api.pedidoTests;

import br.com.marea.api.dto.pedidoDTOS.ItemPedidoRequestDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoDetalhadoResponseDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoRequestDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoResponseDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoStatusUpdateDTO;
import br.com.marea.api.exception.RecursoNaoEncontradoException;
import br.com.marea.api.model.Categoria;
import br.com.marea.api.model.Endereco;
import br.com.marea.api.model.Produto;
import br.com.marea.api.model.ProdutoVariacao;
import br.com.marea.api.model.Usuario;
import br.com.marea.api.repository.CategoriaRepository;
import br.com.marea.api.repository.EnderecoRepository;
import br.com.marea.api.repository.PedidoRepository;
import br.com.marea.api.repository.ProdutoRepository;
import br.com.marea.api.repository.ProdutoVariacaoRepository;
import br.com.marea.api.repository.UsuarioRepository;
import br.com.marea.api.service.PedidoService;
import br.com.marea.api.util.enuns.StatusPedido;
import br.com.marea.api.util.enuns.TipoPerfil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ActiveProfiles("test")
@SpringBootTest(properties = {
        "spring.flyway.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:pedido-robustez-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "app.pedido.minimo-itens=1",
        "app.pedido.minimo-valor=0.00"
})
class PedidoRobustezIntegrationTest {

    private static final AtomicLong SEQUENCIA = new AtomicLong();

    @Autowired
    private PedidoService pedidoService;

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private EnderecoRepository enderecoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private ProdutoVariacaoRepository produtoVariacaoRepository;

    private record Cenario(Usuario usuario, Endereco endereco, ProdutoVariacao variacao) {
    }

    private Cenario criarCenario(int estoque) {
        String sufixo = String.valueOf(SEQUENCIA.incrementAndGet());

        Usuario usuario = new Usuario();
        usuario.setNome("Cliente Robustez " + sufixo);
        usuario.setEmail("robustez" + sufixo + "@teste.com");
        usuario.setSenhaHash("senha-hash");
        usuario.setTipoPerfil(TipoPerfil.CLIENTE);
        usuario.setAtivo(true);
        usuarioRepository.save(usuario);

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
        enderecoRepository.save(endereco);

        Categoria categoria = new Categoria();
        categoria.setNome("Categoria Robustez " + sufixo);
        categoria.setSlug("categoria-robustez-" + sufixo);
        categoria.setAtivo(true);
        categoriaRepository.save(categoria);

        Produto produto = new Produto();
        produto.setCategoria(categoria);
        produto.setNome("Produto Robustez " + sufixo);
        produto.setSlug("produto-robustez-" + sufixo);
        produto.setDescricao("Produto de teste");
        produto.setImagemUrl("https://exemplo.com/produto.png");
        produto.setGuiaMedidas("Guia");
        produto.setPreco(new BigDecimal("100.00"));
        produto.setAtivo(true);
        produto.setPublicado(true);
        produtoRepository.save(produto);

        ProdutoVariacao variacao = new ProdutoVariacao();
        variacao.setProduto(produto);
        variacao.setCor("Padrão");
        variacao.setTamanho("Único");
        variacao.setSku("SKU-ROBUSTEZ-" + sufixo);
        variacao.setEstoque(estoque);
        variacao.setAtivo(true);
        produtoVariacaoRepository.save(variacao);

        return new Cenario(usuario, endereco, variacao);
    }

    private PedidoRequestDTO request(Cenario cenario, int quantidade) {
        ItemPedidoRequestDTO item = new ItemPedidoRequestDTO();
        item.setVariacaoId(cenario.variacao().getId());
        item.setQuantidade(quantidade);

        PedidoRequestDTO dto = new PedidoRequestDTO();
        dto.setEnderecoId(cenario.endereco().getId());
        dto.setItens(List.of(item));

        return dto;
    }

    @Test
    void apenasUmaCompraDeveVenderAUltimaUnidade() throws Exception {
        Cenario cenario = criarCenario(1);

        Callable<Boolean> tentativa = () -> {
            try {
                pedidoService.cadastrar(
                        cenario.usuario().getId(), request(cenario, 1));
                return true;
            } catch (RuntimeException excecao) {
                return false;
            }
        };

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch inicio = new CountDownLatch(1);

        try {
            Future<Boolean> a = executor.submit(() -> {
                inicio.await(5, TimeUnit.SECONDS);
                return tentativa.call();
            });
            Future<Boolean> b = executor.submit(() -> {
                inicio.await(5, TimeUnit.SECONDS);
                return tentativa.call();
            });

            inicio.countDown();

            int sucessos = (a.get(20, TimeUnit.SECONDS) ? 1 : 0)
                    + (b.get(20, TimeUnit.SECONDS) ? 1 : 0);

            assertEquals(1, sucessos,
                    "Somente uma compra deve conseguir a última unidade");
        } finally {
            executor.shutdownNow();
        }

        assertEquals(0, produtoVariacaoRepository
                .findById(cenario.variacao().getId()).orElseThrow().getEstoque());
        assertEquals(1, pedidoRepository
                .findByUsuarioId(cenario.usuario().getId()).size());
    }

    @Test
    void cancelamentoConcorrenteNaoDeveRestaurarEstoqueDuasVezes() throws Exception {
        Cenario cenario = criarCenario(5);
        PedidoResponseDTO pedido = pedidoService.cadastrar(
                cenario.usuario().getId(), request(cenario, 1));

        assertEquals(4, produtoVariacaoRepository
                .findById(cenario.variacao().getId()).orElseThrow().getEstoque());

        PedidoStatusUpdateDTO dto = new PedidoStatusUpdateDTO();
        dto.setStatus(StatusPedido.CANCELADO);

        Callable<Boolean> tentativa = () -> {
            try {
                pedidoService.alterarStatus(pedido.getId(), dto);
                return true;
            } catch (RuntimeException excecao) {
                return false;
            }
        };

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch inicio = new CountDownLatch(1);

        try {
            Future<Boolean> a = executor.submit(() -> {
                inicio.await(5, TimeUnit.SECONDS);
                return tentativa.call();
            });
            Future<Boolean> b = executor.submit(() -> {
                inicio.await(5, TimeUnit.SECONDS);
                return tentativa.call();
            });

            inicio.countDown();

            int sucessos = (a.get(20, TimeUnit.SECONDS) ? 1 : 0)
                    + (b.get(20, TimeUnit.SECONDS) ? 1 : 0);

            assertEquals(1, sucessos,
                    "Somente um cancelamento deve ser aplicado");
        } finally {
            executor.shutdownNow();
        }

        assertEquals(StatusPedido.CANCELADO, pedidoRepository
                .findById(pedido.getId()).orElseThrow().getStatus());
        assertEquals(5, produtoVariacaoRepository
                .findById(cenario.variacao().getId()).orElseThrow().getEstoque());
    }

    @Test
    void mesmaChaveNaoDeveCriarSegundoPedido() {
        Cenario cenario = criarCenario(10);

        PedidoResponseDTO primeiro = pedidoService.cadastrar(
                cenario.usuario().getId(), request(cenario, 2), "chave-repetida");

        PedidoResponseDTO repetido = pedidoService.cadastrar(
                cenario.usuario().getId(), request(cenario, 3), "chave-repetida");

        assertEquals(primeiro.getId(), repetido.getId());
        assertEquals(1, pedidoRepository
                .findByUsuarioId(cenario.usuario().getId()).size());
        assertEquals(8, produtoVariacaoRepository
                .findById(cenario.variacao().getId()).orElseThrow().getEstoque());
    }

    @Test
    void chavesDiferentesDevemCriarPedidosDiferentes() {
        Cenario cenario = criarCenario(10);

        PedidoResponseDTO primeiro = pedidoService.cadastrar(
                cenario.usuario().getId(), request(cenario, 1), "chave-a");

        PedidoResponseDTO segundo = pedidoService.cadastrar(
                cenario.usuario().getId(), request(cenario, 1), "chave-b");

        assertNotEquals(primeiro.getId(), segundo.getId());
        assertEquals(2, pedidoRepository
                .findByUsuarioId(cenario.usuario().getId()).size());
        assertEquals(8, produtoVariacaoRepository
                .findById(cenario.variacao().getId()).orElseThrow().getEstoque());
    }

    @Test
    void chaveMuitoLongaDeveSerRecusadaSemCriarPedido() {
        Cenario cenario = criarCenario(10);
        String chave = "x".repeat(81);

        assertThrows(IllegalArgumentException.class,
                () -> pedidoService.cadastrar(
                        cenario.usuario().getId(), request(cenario, 1), chave));

        assertEquals(0, pedidoRepository
                .findByUsuarioId(cenario.usuario().getId()).size());
        assertEquals(10, produtoVariacaoRepository
                .findById(cenario.variacao().getId()).orElseThrow().getEstoque());
    }

    @Test
    void mesmaChaveSimultaneaNaoDeveCriarSegundoPedido() throws Exception {
        Cenario cenario = criarCenario(10);
        String chave = "chave-concorrente";

        Callable<Long> tentativa = () -> {
            try {
                return pedidoService.cadastrar(
                        cenario.usuario().getId(),
                        request(cenario, 1),
                        chave).getId();
            } catch (RuntimeException excecao) {
                return null;
            }
        };

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch inicio = new CountDownLatch(1);

        try {
            Future<Long> a = executor.submit(() -> {
                inicio.await(5, TimeUnit.SECONDS);
                return tentativa.call();
            });
            Future<Long> b = executor.submit(() -> {
                inicio.await(5, TimeUnit.SECONDS);
                return tentativa.call();
            });

            inicio.countDown();

            List<Long> ids = Arrays.asList(
                    a.get(20, TimeUnit.SECONDS),
                    b.get(20, TimeUnit.SECONDS));

            assertTrue(ids.stream().anyMatch(Objects::nonNull),
                    "Ao menos uma requisição deve criar o pedido");
            assertTrue(ids.stream().filter(Objects::nonNull).distinct().count() <= 1,
                    "As requisições bem-sucedidas devem apontar para o mesmo pedido");
        } finally {
            executor.shutdownNow();
        }

        assertEquals(1, pedidoRepository
                .findByUsuarioId(cenario.usuario().getId()).size());
        assertEquals(9, produtoVariacaoRepository
                .findById(cenario.variacao().getId()).orElseThrow().getEstoque());
    }

    @Test
    void devePaginarPedidosDoUsuario() {
        Cenario cenario = criarCenario(10);

        for (int i = 0; i < 5; i++) {
            pedidoService.cadastrar(
                    cenario.usuario().getId(), request(cenario, 1));
        }

        Page<PedidoDetalhadoResponseDTO> primeiraPagina =
                pedidoService.listarDetalhadosPorUsuario(
                        cenario.usuario().getId(),
                        null,
                        PageRequest.of(0, 2, Sort.by("criadoEm")));

        assertEquals(5, primeiraPagina.getTotalElements());
        assertEquals(3, primeiraPagina.getTotalPages());
        assertEquals(2, primeiraPagina.getContent().size());
        assertTrue(primeiraPagina.isFirst());
        assertFalse(primeiraPagina.isLast());

        Page<PedidoDetalhadoResponseDTO> ultimaPagina =
                pedidoService.listarDetalhadosPorUsuario(
                        cenario.usuario().getId(),
                        null,
                        PageRequest.of(2, 2, Sort.by("criadoEm")));

        assertEquals(1, ultimaPagina.getContent().size());
        assertTrue(ultimaPagina.isLast());

        Page<PedidoDetalhadoResponseDTO> filtrados =
                pedidoService.listarDetalhadosPorUsuario(
                        cenario.usuario().getId(),
                        StatusPedido.PAGO,
                        PageRequest.of(0, 20));

        assertEquals(0, filtrados.getTotalElements());
    }

    @Test
    void deveRetornar404ParaPedidoDeOutroUsuario() {
        Cenario dono = criarCenario(10);
        Cenario outro = criarCenario(10);

        PedidoResponseDTO pedido = pedidoService.cadastrar(
                dono.usuario().getId(), request(dono, 1));

        assertThrows(RecursoNaoEncontradoException.class,
                () -> pedidoService.buscarDetalhadoPorUsuarioEId(
                        outro.usuario().getId(), pedido.getId()));

        assertEquals(1, pedidoRepository
                .findByUsuarioId(dono.usuario().getId()).size());
    }

    @Test
    void devePreservarSnapshotDoEnderecoNoPedido() {
        Cenario cenario = criarCenario(10);

        PedidoResponseDTO pedido = pedidoService.cadastrar(
                cenario.usuario().getId(), request(cenario, 1));

        Endereco endereco = enderecoRepository
                .findById(cenario.endereco().getId())
                .orElseThrow();

        endereco.setLogradouro("Rua Alterada");
        endereco.setNumero("999");
        enderecoRepository.saveAndFlush(endereco);

        PedidoDetalhadoResponseDTO detalhado =
                pedidoService.buscarDetalhadoPorUsuarioEId(
                        cenario.usuario().getId(), pedido.getId());

        assertEquals("Rua Principal",
                detalhado.getEnderecoEntrega().getLogradouro());
        assertEquals("100",
                detalhado.getEnderecoEntrega().getNumero());
    }
}
