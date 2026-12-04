package br.com.marea.api.pedidoTests;

import br.com.marea.api.dto.cupomDTOS.CupomRequestDTO;
import br.com.marea.api.dto.cupomDTOS.CupomResponseDTO;
import br.com.marea.api.dto.pedidoDTOS.ItemPedidoRequestDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoRequestDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoResponseDTO;
import br.com.marea.api.model.Categoria;
import br.com.marea.api.model.Cupom;
import br.com.marea.api.model.Endereco;
import br.com.marea.api.model.Pedido;
import br.com.marea.api.model.Produto;
import br.com.marea.api.model.ProdutoVariacao;
import br.com.marea.api.model.Usuario;
import br.com.marea.api.repository.CategoriaRepository;
import br.com.marea.api.repository.CupomRepository;
import br.com.marea.api.repository.EnderecoRepository;
import br.com.marea.api.repository.PedidoRepository;
import br.com.marea.api.repository.ProdutoRepository;
import br.com.marea.api.repository.ProdutoVariacaoRepository;
import br.com.marea.api.repository.UsuarioRepository;
import br.com.marea.api.service.CupomService;
import br.com.marea.api.service.PedidoService;
import br.com.marea.api.util.enuns.StatusPedido;
import br.com.marea.api.util.enuns.TipoDescontoCupom;
import br.com.marea.api.util.enuns.TipoPerfil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ActiveProfiles("test")
@SpringBootTest(properties = {
        "spring.flyway.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:pedido-expiracao-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "app.pedido.expiracao-horas=24"
})
@Transactional
class PedidoExpiracaoTest {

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

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private CupomService cupomService;

    @Autowired
    private CupomRepository cupomRepository;

    private ProdutoVariacao criarCenario() {
        Usuario usuario = new Usuario();
        usuario.setNome("Cliente Expiração");
        usuario.setEmail("expiracao@teste.com");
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
        categoria.setNome("Categoria Expiração");
        categoria.setSlug("categoria-expiracao");
        categoria.setAtivo(true);
        categoriaRepository.save(categoria);

        Produto produto = new Produto();
        produto.setCategoria(categoria);
        produto.setNome("Produto Expiração");
        produto.setSlug("produto-expiracao");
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
        variacao.setSku("SKU-EXPIRACAO");
        variacao.setEstoque(10);
        variacao.setAtivo(true);

        return produtoVariacaoRepository.save(variacao);
    }

    private PedidoResponseDTO criarPedido(Long usuarioId, Long enderecoId, Long variacaoId) {
        ItemPedidoRequestDTO item = new ItemPedidoRequestDTO();
        item.setVariacaoId(variacaoId);
        item.setQuantidade(1);

        PedidoRequestDTO dto = new PedidoRequestDTO();
        dto.setEnderecoId(enderecoId);
        dto.setItens(List.of(item));

        return pedidoService.cadastrar(usuarioId, dto);
    }

    private CupomResponseDTO criarCupom(String codigo) {
        CupomRequestDTO dto = new CupomRequestDTO();
        dto.setCodigo(codigo);
        dto.setDescricao("Cupom de expiração");
        dto.setTipoDesconto(TipoDescontoCupom.PERCENTUAL);
        dto.setValor(new BigDecimal("10.00"));
        dto.setInicioEm(Instant.now().minus(1, ChronoUnit.HOURS));
        dto.setFimEm(Instant.now().plus(1, ChronoUnit.DAYS));
        dto.setQuantidadeMaxima(5);

        return cupomService.cadastrar(dto);
    }

    @Test
    void deveCancelarPedidoExpiradoERestaurarEstoque() {
        ProdutoVariacao variacao = criarCenario();

        Endereco endereco = enderecoRepository.findAll().get(0);
        Usuario usuario = usuarioRepository.findAll().get(0);

        PedidoResponseDTO pedido = criarPedido(
                usuario.getId(), endereco.getId(), variacao.getId());

        assertEquals(9, produtoVariacaoRepository
                .findById(variacao.getId()).orElseThrow().getEstoque());

        jdbcTemplate.update(
                "UPDATE pedidos SET criado_em = ? WHERE id = ?",
                Timestamp.from(Instant.now().minus(25, ChronoUnit.HOURS)),
                pedido.getId());

        assertEquals(1, pedidoService.cancelarExpirados());

        Pedido salvo = pedidoRepository.findById(pedido.getId()).orElseThrow();

        assertEquals(StatusPedido.CANCELADO, salvo.getStatus());
        assertEquals(10, produtoVariacaoRepository
                .findById(variacao.getId()).orElseThrow().getEstoque());

        // Não restaura duas vezes.
        assertEquals(0, pedidoService.cancelarExpirados());
        assertEquals(10, produtoVariacaoRepository
                .findById(variacao.getId()).orElseThrow().getEstoque());
    }

    @Test
    void naoDeveCancelarPedidoRecente() {
        ProdutoVariacao variacao = criarCenario();
        Endereco endereco = enderecoRepository.findAll().get(0);
        Usuario usuario = usuarioRepository.findAll().get(0);

        criarPedido(usuario.getId(), endereco.getId(), variacao.getId());

        assertEquals(0, pedidoService.cancelarExpirados());
    }

    @Test
    void deveRestaurarUsoDeCupomAoCancelarPedidoExpirado() {
        ProdutoVariacao variacao = criarCenario();
        Endereco endereco = enderecoRepository.findAll().get(0);
        Usuario usuario = usuarioRepository.findAll().get(0);

        CupomResponseDTO cupom = criarCupom("EXPIRA10");

        ItemPedidoRequestDTO item = new ItemPedidoRequestDTO();
        item.setVariacaoId(variacao.getId());
        item.setQuantidade(1);

        PedidoRequestDTO dto = new PedidoRequestDTO();
        dto.setEnderecoId(endereco.getId());
        dto.setItens(List.of(item));
        dto.setCupomCodigo("expira10");

        PedidoResponseDTO pedido = pedidoService.cadastrar(usuario.getId(), dto);

        Cupom usado = cupomRepository.findById(cupom.getId()).orElseThrow();
        assertEquals(1, usado.getQuantidadeUsada());

        jdbcTemplate.update(
                "UPDATE pedidos SET criado_em = ? WHERE id = ?",
                Timestamp.from(Instant.now().minus(25, ChronoUnit.HOURS)),
                pedido.getId());

        assertEquals(1, pedidoService.cancelarExpirados());

        Cupom devolvido = cupomRepository.findById(cupom.getId()).orElseThrow();

        assertEquals(0, devolvido.getQuantidadeUsada());
        assertEquals(StatusPedido.CANCELADO,
                pedidoRepository.findById(pedido.getId()).orElseThrow().getStatus());
    }
}
