package br.com.marea.api.pedidoTests;

import br.com.marea.api.model.Categoria;
import br.com.marea.api.model.Endereco;
import br.com.marea.api.model.ItemPedido;
import br.com.marea.api.model.Pedido;
import br.com.marea.api.model.Produto;
import br.com.marea.api.model.ProdutoVariacao;
import br.com.marea.api.model.Usuario;
import br.com.marea.api.repository.CategoriaRepository;
import br.com.marea.api.repository.EnderecoRepository;
import br.com.marea.api.repository.ItemPedidoRepository;
import br.com.marea.api.repository.PedidoRepository;
import br.com.marea.api.repository.ProdutoRepository;
import br.com.marea.api.repository.ProdutoVariacaoRepository;
import br.com.marea.api.repository.UsuarioRepository;
import br.com.marea.api.util.enuns.StatusPedido;
import br.com.marea.api.util.enuns.TipoPerfil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(properties = {
        "spring.flyway.enabled=false",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
class PedidoRepositoryTest {

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private ItemPedidoRepository itemPedidoRepository;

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

    private Usuario criarUsuario(String email) {
        Usuario usuario = new Usuario();
        usuario.setNome("Cliente Teste");
        usuario.setEmail(email);
        usuario.setSenhaHash("senha-hash");
        usuario.setCpf(null);
        usuario.setTelefone("11999999999");
        usuario.setTipoPerfil(TipoPerfil.CLIENTE);
        usuario.setAtivo(true);

        return usuarioRepository.save(usuario);
    }

    private Endereco criarEndereco(Usuario usuario) {
        Endereco endereco = new Endereco();
        endereco.setUsuario(usuario);
        endereco.setApelido("Casa");
        endereco.setDestinatario("Cliente Teste");
        endereco.setCep("58000000");
        endereco.setLogradouro("Rua Principal");
        endereco.setNumero("100");
        endereco.setBairro("Centro");
        endereco.setCidade("João Pessoa");
        endereco.setUf("PB");
        endereco.setPrincipal(true);
        endereco.setAtivo(true);

        return enderecoRepository.save(endereco);
    }

    private Produto criarProduto() {
        Categoria categoria = new Categoria();
        categoria.setNome("Eletrônicos");
        categoria.setSlug("eletronicos");
        categoria.setAtivo(true);
        categoriaRepository.save(categoria);

        Produto produto = new Produto();
        produto.setCategoria(categoria);
        produto.setNome("Notebook");
        produto.setSlug("notebook");
        produto.setPreco(new BigDecimal("3500.00"));
        produto.setAtivo(true);

        produtoRepository.save(produto);

        ProdutoVariacao variacao = new ProdutoVariacao();
        variacao.setProduto(produto);
        variacao.setCor("Padrão");
        variacao.setTamanho("Único");
        variacao.setSku("SKU-" + produto.getSlug());
        variacao.setEstoque(10);
        variacao.setAtivo(true);
        produtoVariacaoRepository.save(variacao);

        return produto;
    }

    private Pedido criarPedido(Usuario usuario, Endereco endereco, Produto produto,
            StatusPedido status) {
        Pedido pedido = new Pedido();
        pedido.setUsuario(usuario);
        pedido.setEndereco(endereco);
        pedido.setStatus(status);
        pedido.setSubtotal(new BigDecimal("3500.00"));
        pedido.setFrete(new BigDecimal("20.00"));
        pedido.setTotal(new BigDecimal("3520.00"));

        ProdutoVariacao variacao = produtoVariacaoRepository
                .findByProdutoId(produto.getId()).get(0);

        ItemPedido item = new ItemPedido();
        item.setPedido(pedido);
        item.setVariacao(variacao);
        item.setQuantidade(1);
        item.setPrecoUnitario(produto.getPreco());

        pedido.getItens().add(item);

        return pedidoRepository.saveAndFlush(pedido);
    }

    @Test
    void deveCadastrarPedidoComItem() {
        Usuario usuario = criarUsuario("cliente@email.com");
        Endereco endereco = criarEndereco(usuario);
        Produto produto = criarProduto();

        Pedido pedido = criarPedido(usuario, endereco, produto,
                StatusPedido.AGUARDANDO_PAGAMENTO);

        assertNotNull(pedido.getId());
        assertEquals(1, pedido.getItens().size());
        assertNotNull(pedido.getItens().get(0).getId());
    }

    @Test
    void deveBuscarPedidosPorUsuario() {
        Usuario usuario = criarUsuario("cliente@email.com");
        Endereco endereco = criarEndereco(usuario);
        Produto produto = criarProduto();
        criarPedido(usuario, endereco, produto, StatusPedido.AGUARDANDO_PAGAMENTO);

        List<Pedido> resultado = pedidoRepository.findByUsuarioId(usuario.getId());

        assertFalse(resultado.isEmpty());
    }

    @Test
    void deveBuscarPedidosPorStatus() {
        Usuario usuario = criarUsuario("cliente@email.com");
        Endereco endereco = criarEndereco(usuario);
        Produto produto = criarProduto();
        criarPedido(usuario, endereco, produto, StatusPedido.PAGO);

        List<Pedido> resultado = pedidoRepository.findByStatus(StatusPedido.PAGO);

        assertFalse(resultado.isEmpty());
        assertTrue(resultado.stream().allMatch(p -> p.getStatus() == StatusPedido.PAGO));
    }

    @Test
    void deveBuscarPedidosPorUsuarioEStatus() {
        Usuario usuario = criarUsuario("cliente@email.com");
        Endereco endereco = criarEndereco(usuario);
        Produto produto = criarProduto();
        criarPedido(usuario, endereco, produto, StatusPedido.EM_SEPARACAO);

        List<Pedido> resultado = pedidoRepository.findByUsuarioIdAndStatus(
                usuario.getId(), StatusPedido.EM_SEPARACAO);

        assertFalse(resultado.isEmpty());
    }

    @Test
    void deveBuscarPedidoPorIdEUsuario() {
        Usuario usuario = criarUsuario("cliente@email.com");
        Endereco endereco = criarEndereco(usuario);
        Produto produto = criarProduto();
        Pedido pedido = criarPedido(usuario, endereco, produto,
                StatusPedido.AGUARDANDO_PAGAMENTO);

        Optional<Pedido> resultado = pedidoRepository.findByIdAndUsuarioId(
                pedido.getId(), usuario.getId());

        assertTrue(resultado.isPresent());
    }

    @Test
    void deveVerificarSeEnderecoPossuiPedidos() {
        Usuario usuario = criarUsuario("cliente@email.com");
        Endereco endereco = criarEndereco(usuario);
        Produto produto = criarProduto();
        criarPedido(usuario, endereco, produto, StatusPedido.AGUARDANDO_PAGAMENTO);

        assertTrue(pedidoRepository.existsByEnderecoId(endereco.getId()));
    }

    @Test
    void deveBuscarPedidosPorEndereco() {
        Usuario usuario = criarUsuario("cliente@email.com");
        Endereco endereco = criarEndereco(usuario);
        Produto produto = criarProduto();
        criarPedido(usuario, endereco, produto, StatusPedido.AGUARDANDO_PAGAMENTO);

        List<Pedido> resultado = pedidoRepository.findByEnderecoId(endereco.getId());

        assertFalse(resultado.isEmpty());
    }

    @Test
    void deveBuscarItensPorPedido() {
        Usuario usuario = criarUsuario("cliente@email.com");
        Endereco endereco = criarEndereco(usuario);
        Produto produto = criarProduto();
        Pedido pedido = criarPedido(usuario, endereco, produto,
                StatusPedido.AGUARDANDO_PAGAMENTO);

        List<ItemPedido> resultado = itemPedidoRepository.findByPedidoId(pedido.getId());

        assertEquals(1, resultado.size());
        assertEquals(new BigDecimal("3500.00"), resultado.get(0).getSubtotal());
    }

    @Test
    void deveExcluirItensAoExcluirPedido() {
        Usuario usuario = criarUsuario("cliente@email.com");
        Endereco endereco = criarEndereco(usuario);
        Produto produto = criarProduto();
        Pedido pedido = criarPedido(usuario, endereco, produto,
                StatusPedido.CANCELADO);

        Long pedidoId = pedido.getId();

        pedidoRepository.delete(pedido);
        pedidoRepository.flush();

        assertFalse(pedidoRepository.existsById(pedidoId));
        assertFalse(itemPedidoRepository.existsByPedidoId(pedidoId));
    }
}
