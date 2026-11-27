package br.com.marea.api.produtoTests;

import br.com.marea.api.dto.produtoDTOS.ProdutoRequestDTO;
import br.com.marea.api.dto.produtoDTOS.ProdutoResponseDTO;
import br.com.marea.api.dto.produtoDTOS.ProdutoUpdateDTO;
import br.com.marea.api.exception.InformacaoJaCadastradaException;
import br.com.marea.api.model.Categoria;
import br.com.marea.api.model.Produto;
import br.com.marea.api.repository.CategoriaRepository;
import br.com.marea.api.repository.ProdutoRepository;
import br.com.marea.api.service.CategoriaService;
import br.com.marea.api.service.ProdutoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@ActiveProfiles("test")
@SpringBootTest(properties = {
        "spring.flyway.enabled=false",
        "spring.datasource.url=jdbc:h2:mem:produto-service-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false"
})
@Transactional
class ProdutoServiceTest {

    @Autowired
    private ProdutoService produtoService;

    @Autowired
    private CategoriaService categoriaService;

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    private Categoria criarCategoria(boolean ativo) {
        Categoria categoria = new Categoria();
        categoria.setNome("Categoria " + System.nanoTime());
        categoria.setSlug("categoria-" + System.nanoTime());
        categoria.setAtivo(ativo);

        return categoriaRepository.save(categoria);
    }

    private ProdutoRequestDTO criarRequest(Categoria categoria, String slug) {
        ProdutoRequestDTO dto = new ProdutoRequestDTO();
        dto.setCategoriaId(categoria.getId());
        dto.setNome("Produto Teste");
        dto.setSlug(slug);
        dto.setDescricao("Descrição do produto");
        dto.setPreco(new BigDecimal("99.90"));
        dto.setEstoque(10);
        dto.setImagemUrl("https://exemplo.com/produto.png");

        return dto;
    }

    @Test
    void deveCadastrarProdutoAtivo() {
        Categoria categoria = criarCategoria(true);

        ProdutoResponseDTO resposta = produtoService.cadastrar(
                criarRequest(categoria, "produto-teste"));

        assertNotNull(resposta.getId());
        assertTrue(resposta.isAtivo());
        assertEquals(categoria.getId(), resposta.getCategoriaId());
        assertEquals(10, resposta.getEstoque());
    }

    @Test
    void deveImpedirSlugDuplicado() {
        Categoria categoria = criarCategoria(true);
        produtoService.cadastrar(criarRequest(categoria, "produto-duplicado"));

        assertThrows(InformacaoJaCadastradaException.class,
                () -> produtoService.cadastrar(
                        criarRequest(categoria, "produto-duplicado")));
    }

    @Test
    void deveImpedirProdutoEmCategoriaInativa() {
        Categoria categoria = criarCategoria(false);

        assertThrows(IllegalArgumentException.class,
                () -> produtoService.cadastrar(
                        criarRequest(categoria, "produto-categoria-inativa")));
    }

    @Test
    void deveImpedirPrecoNegativo() {
        Categoria categoria = criarCategoria(true);
        ProdutoRequestDTO dto = criarRequest(categoria, "produto-preco-negativo");
        dto.setPreco(new BigDecimal("-1.00"));

        assertThrows(IllegalArgumentException.class,
                () -> produtoService.cadastrar(dto));
    }

    @Test
    void deveImpedirEstoqueNegativo() {
        Categoria categoria = criarCategoria(true);
        ProdutoRequestDTO dto = criarRequest(categoria, "produto-estoque-negativo");
        dto.setEstoque(-1);

        assertThrows(IllegalArgumentException.class,
                () -> produtoService.cadastrar(dto));
    }

    @Test
    void deveAtualizarProduto() {
        Categoria categoria = criarCategoria(true);
        ProdutoResponseDTO produto = produtoService.cadastrar(
                criarRequest(categoria, "produto-atualizar"));

        ProdutoUpdateDTO dto = new ProdutoUpdateDTO();
        dto.setCategoriaId(categoria.getId());
        dto.setNome("Produto Atualizado");
        dto.setSlug("produto-atualizado");
        dto.setDescricao("Nova descrição");
        dto.setPreco(new BigDecimal("150.00"));
        dto.setEstoque(20);
        dto.setImagemUrl("https://exemplo.com/novo.png");

        ProdutoResponseDTO atualizado = produtoService.atualizar(produto.getId(), dto);

        assertEquals("Produto Atualizado", atualizado.getNome());
        assertEquals(new BigDecimal("150.00"), atualizado.getPreco());
        assertEquals(20, atualizado.getEstoque());
    }

    @Test
    void deveImpedirAtualizacaoComSlugDeOutroProduto() {
        Categoria categoria = criarCategoria(true);
        produtoService.cadastrar(criarRequest(categoria, "produto-um"));
        ProdutoResponseDTO produtoDois = produtoService.cadastrar(
                criarRequest(categoria, "produto-dois"));

        ProdutoUpdateDTO dto = new ProdutoUpdateDTO();
        dto.setCategoriaId(categoria.getId());
        dto.setNome("Produto Dois");
        dto.setSlug("produto-um");
        dto.setPreco(new BigDecimal("10.00"));
        dto.setEstoque(1);

        assertThrows(InformacaoJaCadastradaException.class,
                () -> produtoService.atualizar(produtoDois.getId(), dto));
    }

    @Test
    void deveDesativarEAtivarProduto() {
        Categoria categoria = criarCategoria(true);
        ProdutoResponseDTO produto = produtoService.cadastrar(
                criarRequest(categoria, "produto-situacao"));

        assertFalse(produtoService.desativar(produto.getId()).isAtivo());
        assertTrue(produtoService.ativar(produto.getId()).isAtivo());
    }

    @Test
    void deveFiltrarProdutosPorCategoriaEPreco() {
        Categoria categoria = criarCategoria(true);
        produtoService.cadastrar(criarRequest(categoria, "produto-filtro"));

        List<Produto> porCategoria = produtoService.filtrarPorCategoria(categoria.getId());
        List<Produto> porPreco = produtoService.filtrarPorPreco(
                new BigDecimal("0.00"), new BigDecimal("100.00"));

        assertFalse(porCategoria.isEmpty());
        assertFalse(porPreco.isEmpty());
    }

    @Test
    void deveExcluirProdutoSemPedidos() {
        Categoria categoria = criarCategoria(true);
        ProdutoResponseDTO produto = produtoService.cadastrar(
                criarRequest(categoria, "produto-excluir"));

        produtoService.excluir(produto.getId());

        assertFalse(produtoRepository.existsById(produto.getId()));
    }

    @Test
    void deveImpedirExclusaoDeCategoriaComProdutos() {
        Categoria categoria = criarCategoria(true);
        produtoService.cadastrar(criarRequest(categoria, "produto-categoria-protegida"));

        assertThrows(IllegalArgumentException.class,
                () -> categoriaService.excluir(categoria.getId()));
    }
}
