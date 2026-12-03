package br.com.marea.api.pedidoTests;

import br.com.marea.api.dto.pedidoDTOS.ItemPedidoRequestDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoRequestDTO;
import br.com.marea.api.dto.pedidoDTOS.PedidoResponseDTO;
import br.com.marea.api.model.Categoria;
import br.com.marea.api.model.Endereco;
import br.com.marea.api.model.Produto;
import br.com.marea.api.model.ProdutoVariacao;
import br.com.marea.api.model.Usuario;
import br.com.marea.api.repository.CategoriaRepository;
import br.com.marea.api.repository.EnderecoRepository;
import br.com.marea.api.repository.ProdutoRepository;
import br.com.marea.api.repository.ProdutoVariacaoRepository;
import br.com.marea.api.repository.UsuarioRepository;
import br.com.marea.api.service.PedidoService;
import br.com.marea.api.util.enuns.TipoPerfil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ActiveProfiles("test")
@SpringBootTest(properties = {
        "spring.flyway.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:pedido-minimo-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false",
        "app.pedido.minimo-itens=6",
        "app.pedido.minimo-valor=300.00"
})
@Transactional
class PedidoMinimoIntegrationTest {

    @Autowired
    private PedidoService pedidoService;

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

    private Usuario usuario;
    private Endereco endereco;

    private ProdutoVariacao criarCenario(String preco) {
        usuario = new Usuario();
        usuario.setNome("Cliente Mínimo");
        usuario.setEmail("minimo@teste.com");
        usuario.setSenhaHash("senha-hash");
        usuario.setTipoPerfil(TipoPerfil.CLIENTE);
        usuario.setAtivo(true);
        usuarioRepository.save(usuario);

        endereco = new Endereco();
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
        categoria.setNome("Categoria Mínimo");
        categoria.setSlug("categoria-minimo");
        categoria.setAtivo(true);
        categoriaRepository.save(categoria);

        Produto produto = new Produto();
        produto.setCategoria(categoria);
        produto.setNome("Produto Mínimo");
        produto.setSlug("produto-minimo");
        produto.setDescricao("Produto de teste");
        produto.setImagemUrl("https://exemplo.com/produto.png");
        produto.setGuiaMedidas("Guia");
        produto.setPreco(new BigDecimal(preco));
        produto.setAtivo(true);
        produto.setPublicado(true);
        produtoRepository.save(produto);

        ProdutoVariacao variacao = new ProdutoVariacao();
        variacao.setProduto(produto);
        variacao.setCor("Padrão");
        variacao.setTamanho("Único");
        variacao.setSku("SKU-MINIMO-" + preco);
        variacao.setEstoque(100);
        variacao.setAtivo(true);

        return produtoVariacaoRepository.save(variacao);
    }

    private PedidoRequestDTO request(Long variacaoId, int quantidade) {
        ItemPedidoRequestDTO item = new ItemPedidoRequestDTO();
        item.setVariacaoId(variacaoId);
        item.setQuantidade(quantidade);

        PedidoRequestDTO dto = new PedidoRequestDTO();
        dto.setEnderecoId(endereco.getId());
        dto.setItens(List.of(item));

        return dto;
    }

    @Test
    void deveRecusarPedidoAbaixoDosMinimos() {
        ProdutoVariacao variacao = criarCenario("50.00");

        assertThrows(IllegalArgumentException.class,
                () -> pedidoService.cadastrar(
                        usuario.getId(), request(variacao.getId(), 5)));
    }

    @Test
    void deveAceitarPedidoComSeisPecas() {
        ProdutoVariacao variacao = criarCenario("100.00");

        PedidoResponseDTO resposta = assertDoesNotThrow(
                () -> pedidoService.cadastrar(
                        usuario.getId(), request(variacao.getId(), 6)));

        assertEquals(new BigDecimal("600.00"), resposta.getSubtotal());
    }

    @Test
    void deveAceitarPedidoComValorMinimo() {
        ProdutoVariacao variacao = criarCenario("300.00");

        assertDoesNotThrow(() -> pedidoService.cadastrar(
                usuario.getId(), request(variacao.getId(), 1)));
    }
}
