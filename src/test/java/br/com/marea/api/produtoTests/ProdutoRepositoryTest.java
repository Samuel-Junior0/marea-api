package br.com.marea.api.produtoTests;

import br.com.marea.api.model.Categoria;
import br.com.marea.api.model.Produto;
import br.com.marea.api.repository.CategoriaRepository;
import br.com.marea.api.repository.ProdutoRepository;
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
class ProdutoRepositoryTest {

    @Autowired
    private ProdutoRepository produtoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    private Categoria criarCategoria() {
        Categoria categoria = new Categoria();
        categoria.setNome("Eletrônicos");
        categoria.setSlug("eletronicos");
        categoria.setDescricao("Produtos eletrônicos");
        categoria.setAtivo(true);

        return categoriaRepository.save(categoria);
    }

    private Produto criarProduto(Categoria categoria) {
        Produto produto = new Produto();
        produto.setCategoria(categoria);
        produto.setNome("Notebook");
        produto.setSlug("notebook");
        produto.setDescricao("Notebook de teste");
        produto.setPreco(new BigDecimal("3500.00"));
        produto.setEstoque(10);
        produto.setImagemUrl("https://exemplo.com/notebook.png");
        produto.setAtivo(true);

        return produtoRepository.save(produto);
    }

    @Test
    void deveCadastrarProduto() {
        Produto produto = criarProduto(criarCategoria());

        assertNotNull(produto.getId());
        assertEquals("Notebook", produto.getNome());
    }

    @Test
    void deveBuscarProdutoPorSlug() {
        criarProduto(criarCategoria());

        Optional<Produto> resultado = produtoRepository.findBySlug("notebook");

        assertTrue(resultado.isPresent());
        assertEquals("Notebook", resultado.get().getNome());
    }

    @Test
    void deveVerificarSeSlugExiste() {
        criarProduto(criarCategoria());

        assertTrue(produtoRepository.existsBySlug("notebook"));
        assertFalse(produtoRepository.existsBySlug("inexistente"));
    }

    @Test
    void deveBuscarProdutosPorStatus() {
        criarProduto(criarCategoria());

        List<Produto> resultado = produtoRepository.findByAtivo(true);

        assertFalse(resultado.isEmpty());
        assertTrue(resultado.stream().allMatch(Produto::isAtivo));
    }

    @Test
    void deveBuscarProdutosPorCategoria() {
        Categoria categoria = criarCategoria();
        criarProduto(categoria);

        List<Produto> resultado = produtoRepository.findByCategoriaId(categoria.getId());

        assertFalse(resultado.isEmpty());
    }

    @Test
    void deveBuscarProdutosPorCategoriaEStatus() {
        Categoria categoria = criarCategoria();
        criarProduto(categoria);

        List<Produto> resultado = produtoRepository.findByCategoriaIdAndAtivo(
                categoria.getId(), true);

        assertFalse(resultado.isEmpty());
    }

    @Test
    void deveBuscarProdutoPorParteDoNome() {
        criarProduto(criarCategoria());

        List<Produto> resultado = produtoRepository.findByNomeContainingIgnoreCase("note");

        assertFalse(resultado.isEmpty());
    }

    @Test
    void deveBuscarProdutosPorFaixaDePreco() {
        criarProduto(criarCategoria());

        List<Produto> resultado = produtoRepository.findByPrecoBetween(
                new BigDecimal("1000.00"), new BigDecimal("4000.00"));

        assertFalse(resultado.isEmpty());
    }

    @Test
    void deveVerificarSeCategoriaPossuiProdutos() {
        Categoria categoria = criarCategoria();
        criarProduto(categoria);

        assertTrue(produtoRepository.existsByCategoriaId(categoria.getId()));
    }

    @Test
    void deveAtualizarProduto() {
        Produto produto = criarProduto(criarCategoria());

        produto.setNome("Notebook Atualizado");
        produto.setPreco(new BigDecimal("4000.00"));

        Produto atualizado = produtoRepository.saveAndFlush(produto);

        assertEquals("Notebook Atualizado", atualizado.getNome());
        assertEquals(new BigDecimal("4000.00"), atualizado.getPreco());
    }

    @Test
    void deveExcluirProduto() {
        Produto produto = criarProduto(criarCategoria());
        Long id = produto.getId();

        produtoRepository.deleteById(id);

        assertFalse(produtoRepository.existsById(id));
    }
}
